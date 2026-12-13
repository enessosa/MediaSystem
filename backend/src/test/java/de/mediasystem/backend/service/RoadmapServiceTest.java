package de.mediasystem.backend.service;

import de.mediasystem.backend.db.RoadmapRepository;
import de.mediasystem.backend.db.UserRepository;
import de.mediasystem.backend.model.Roadmap;
import de.mediasystem.backend.model.RoadmapScope;
import de.mediasystem.backend.model.roles.User;
import de.mediasystem.backend.service.exception.InvalidRoadmapException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoadmapServiceTest {

    private static final String VALID = "{\"nodes\":[{\"id\":\"n1\"}],\"edges\":[]}";

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RoadmapService roadmapService;

    private User user() {
        User user = new User();
        user.setId(7L);
        user.setUsername("enes");
        return user;
    }

    @Test
    void getRoadmapReturnsEmptyRoadmapWhenNothingIsSaved() {
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(user()));
        when(roadmapRepository.findByUserIdAndScope(7L, RoadmapScope.ALL)).thenReturn(Optional.empty());

        assertThat(roadmapService.getRoadmap("enes", RoadmapScope.ALL)).isEqualTo(RoadmapService.EMPTY_ROADMAP);
    }

    @Test
    void getRoadmapReturnsSavedContent() {
        Roadmap roadmap = new Roadmap();
        roadmap.setContent(VALID);
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(user()));
        when(roadmapRepository.findByUserIdAndScope(7L, RoadmapScope.GAME)).thenReturn(Optional.of(roadmap));

        assertThat(roadmapService.getRoadmap("enes", RoadmapScope.GAME)).isEqualTo(VALID);
    }

    @Test
    void saveRoadmapCreatesNewRoadmapForUserAndScope() {
        User user = user();
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(user));
        when(roadmapRepository.findByUserIdAndScope(7L, RoadmapScope.ANIME)).thenReturn(Optional.empty());

        roadmapService.saveRoadmap("enes", RoadmapScope.ANIME, VALID);

        ArgumentCaptor<Roadmap> saved = ArgumentCaptor.forClass(Roadmap.class);
        verify(roadmapRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(user);
        assertThat(saved.getValue().getScope()).isEqualTo(RoadmapScope.ANIME);
        assertThat(saved.getValue().getContent()).isEqualTo(VALID);
    }

    @Test
    void saveRoadmapOverwritesExistingRoadmap() {
        Roadmap existing = new Roadmap();
        existing.setContent(RoadmapService.EMPTY_ROADMAP);
        when(userRepository.findByUsername("enes")).thenReturn(Optional.of(user()));
        when(roadmapRepository.findByUserIdAndScope(7L, RoadmapScope.ALL)).thenReturn(Optional.of(existing));

        roadmapService.saveRoadmap("enes", RoadmapScope.ALL, VALID);

        verify(roadmapRepository).save(existing);
        assertThat(existing.getContent()).isEqualTo(VALID);
    }

    @Test
    void saveRoadmapRejectsInvalidJson() {
        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, "{nodes:"))
                .isInstanceOf(InvalidRoadmapException.class);
        verify(roadmapRepository, never()).save(any());
    }

    @Test
    void saveRoadmapRejectsDocumentWithoutNodesAndEdges() {
        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, "{\"nodes\":[]}"))
                .isInstanceOf(InvalidRoadmapException.class);
        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, "[]"))
                .isInstanceOf(InvalidRoadmapException.class);
    }

    @Test
    void saveRoadmapRejectsTooLargeDocument() {
        String huge = "{\"nodes\":[],\"edges\":[],\"x\":\"" + "a".repeat(RoadmapService.MAX_CONTENT_LENGTH) + "\"}";

        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, huge))
                .isInstanceOf(InvalidRoadmapException.class);
        verify(roadmapRepository, never()).save(any());
    }
}
