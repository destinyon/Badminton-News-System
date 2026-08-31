package com.example.server.model;

import java.util.List;

public record ArticleSearchResult(long total, List<Long> articleIds) {
}
