package de.mediasystem.backend.api;

import de.mediasystem.backend.model.RoadmapScope;
import de.mediasystem.backend.service.RoadmapService;
import lombok.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoadmapControllerTest {

    @Mock
    private RoadmapService roadmapService;

    @InjectMocks
    private RoadmapController roadmapController;

    @Test
    void getRoadmapReturnsContentOfLoggedInUser() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("enes");
        when(roadmapService.getRoadmap("enes", RoadmapScope.SERIES)).thenReturn("{\"nodes\":[],\"edges\":[]}");

        ResponseEntity<@NonNull String> response = roadmapController.getRoadmap(RoadmapScope.SERIES, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("{\"nodes\":[],\"edges\":[]}");
    }

    @Test
    void saveRoadmapReturnsNoContentAndPassesContentToService() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("enes");

        ResponseEntity<@NonNull Void> response =
                roadmapController.saveRoadmap(RoadmapScope.ALL, "{\"nodes\":[],\"edges\":[]}", authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(roadmapService).saveRoadmap("enes", RoadmapScope.ALL, "{\"nodes\":[],\"edges\":[]}");
    }
}
