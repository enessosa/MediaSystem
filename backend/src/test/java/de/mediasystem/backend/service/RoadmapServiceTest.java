package de.mediasystem.backend.service;

import de.mediasystem.backend.db.store.RoadmapStore;
import de.mediasystem.backend.model.RoadmapScope;
import de.mediasystem.backend.service.exception.InvalidRoadmapException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoadmapServiceTest {

    private static final String VALID = "{\"nodes\":[{\"id\":\"n1\"}],\"edges\":[]}";

    @Mock
    private RoadmapStore roadmapStore;

    @InjectMocks
    private RoadmapService roadmapService;

    @Test
    void getRoadmapReturnsEmptyRoadmapWhenNothingIsSaved() {
        when(roadmapStore.findContent("enes", RoadmapScope.ALL)).thenReturn(Optional.empty());

        assertThat(roadmapService.getRoadmap("enes", RoadmapScope.ALL)).isEqualTo(RoadmapService.EMPTY_ROADMAP);
    }

    @Test
    void getRoadmapReturnsSavedContent() {
        when(roadmapStore.findContent("enes", RoadmapScope.GAME)).thenReturn(Optional.of(VALID));

        assertThat(roadmapService.getRoadmap("enes", RoadmapScope.GAME)).isEqualTo(VALID);
    }

    @Test
    void saveRoadmapStoresValidDocumentUnchanged() {
        roadmapService.saveRoadmap("enes", RoadmapScope.ANIME, VALID);

        verify(roadmapStore).saveContent("enes", RoadmapScope.ANIME, VALID);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" ", "{nodes:", "[]", "{\"nodes\":[]}", "{\"nodes\":{},\"edges\":[]}"})
    void saveRoadmapRejectsInvalidDocument(String content) {
        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, content))
                .isInstanceOf(InvalidRoadmapException.class);
        verifyNoInteractions(roadmapStore);
    }

    @Test
    void saveRoadmapRejectsTooLargeDocument() {
        String huge = "{\"nodes\":[],\"edges\":[],\"x\":\"" + "a".repeat(RoadmapService.MAX_CONTENT_LENGTH) + "\"}";

        assertThatThrownBy(() -> roadmapService.saveRoadmap("enes", RoadmapScope.ALL, huge))
                .isInstanceOf(InvalidRoadmapException.class);
        verifyNoInteractions(roadmapStore);
    }
}
