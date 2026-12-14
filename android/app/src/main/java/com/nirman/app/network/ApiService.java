package com.nirman.app.network;

import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.network.model.DatasetsResponse;
import com.nirman.app.network.model.ExplainRequest;
import com.nirman.app.network.model.ExplainResponse;
import com.nirman.app.network.model.HealthResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface ApiService {

    @GET("api/nirman/health")
    Call<HealthResponse> getHealth();

    @GET("api/nirman/datasets")
    Call<DatasetsResponse> getDatasets();

    @POST("api/nirman/analyze")
    Call<AnalyzeResponse> analyze(@Body AnalyzeRequest request);

    @POST("api/nirman/explain")
    Call<ExplainResponse> explain(@Body ExplainRequest request);
}