package com.catalog.exception;

/**
 * Signals that the search read model cannot currently serve a query.
 */
public class SearchUnavailableException extends RuntimeException {

    /**
     * Creates a search availability exception with the original cause.
     *
     * @param cause Root failure from Elasticsearch or search transport.
     */
    public SearchUnavailableException(Throwable cause) {
        super("Search service temporarily unavailable", cause);
    }
}
