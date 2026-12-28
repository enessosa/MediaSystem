package de.mediasystem.backend.model;

import java.util.List;
import java.util.Set;

public record SearchResult(List<MediaItem> items, Set<MediaType> failedTypes) { }
