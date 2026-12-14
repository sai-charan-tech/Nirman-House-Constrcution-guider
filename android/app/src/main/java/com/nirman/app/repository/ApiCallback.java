package com.nirman.app.repository;

/** Simple success/failure callback so activities don't depend on Retrofit types directly. */
public interface ApiCallback<T> {
    void onSuccess(T result);

    /** userMessage is already a display-ready string (no internet / backend down / server error). */
    void onError(String userMessage);
}
