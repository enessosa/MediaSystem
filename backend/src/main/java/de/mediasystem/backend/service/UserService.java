package de.mediasystem.backend.service;


import de.mediasystem.backend.api.action.PasswordChange;
import de.mediasystem.backend.db.store.UserStore;
import de.mediasystem.backend.model.User;
import de.mediasystem.backend.service.exception.LastAdminException;
import de.mediasystem.backend.service.exception.WrongPasswordException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserStore userStore;

    public UserService(UserStore userStore) {
        this.userStore = userStore;
    }

    /**
     * gets userid  by usename.
     * @param username the username
     * @return the id
     */
    public Long getUserIdByUsername(String username) {
        return getCurrentUser(username).id();
    }

    /**
     * this method gets the user with only the username.
     * @param username the username
     * @return user data
     */
    public User getCurrentUser(String username) {
        return userStore.findByUsername(username).orElseThrow();
    }

    /**
     * Ändert das Passwort, nachdem das aktuelle Passwort bestätigt wurde.
     * @param username der eingeloggte Nutzer
     * @param change aktuelles und neues Passwort
     * @throws WrongPasswordException wenn das aktuelle Passwort nicht stimmt
     */
    @Transactional
    public void changePassword(String username, PasswordChange change) {
        User user = getCurrentUser(username);
        checkPassword(user, change.currentPassword());
        userStore.changePassword(user.id(), change.newPassword());
    }

    /**
     * Löscht den Account nach Passwort-Bestätigung (DSGVO Art. 17). Die UserEntries des Nutzers löscht die
     * Datenbank selbst (user_entry.user_id ... ON DELETE CASCADE, siehe V1__init.sql). Die MediaItems bleiben,
     * da sie nutzerübergreifend geteilt sind.
     * @param username der eingeloggte Nutzer
     * @param password das Passwort zur Bestätigung
     * @throws WrongPasswordException wenn das Passwort nicht stimmt
     * @throws LastAdminException wenn der Nutzer der einzige Admin ist
     */
    @Transactional
    public void deleteAccount(String username, String password) {
        User user = getCurrentUser(username);
        checkPassword(user, password);
        if (user.admin() && userStore.countAdmins() <= 1) {
            throw new LastAdminException();
        }
        userStore.delete(user.id());
    }

    private void checkPassword(User user, String password) {
        if (!userStore.passwordMatches(user.id(), password)) {
            throw new WrongPasswordException();
        }
    }
}
