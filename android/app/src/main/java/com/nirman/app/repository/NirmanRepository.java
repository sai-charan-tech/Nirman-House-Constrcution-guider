package com.nirman.app.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.google.gson.Gson;
import com.nirman.app.R;
import com.nirman.app.db.AppDatabase;
import com.nirman.app.db.ReportEntity;
import com.nirman.app.db.SavedLocationEntity;
import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.models.ApiError;
import com.nirman.app.network.ApiClient;
import com.nirman.app.utils.NetworkUtils;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NirmanRepository {

    private static volatile NirmanRepository instance;

    private final AppDatabase db;
    private final Gson gson = new Gson();
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Context appContext;

    private NirmanRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.db = AppDatabase.getInstance(appContext);
    }

    public static NirmanRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (NirmanRepository.class) {
                if (instance == null) {
                    instance = new NirmanRepository(context);
                }
            }
        }
        return instance;
    }

    public void analyze(AnalyzeRequest request, ApiCallback<AnalyzeResponse> callback) {
        if (!NetworkUtils.isConnected(appContext)) {
            callback.onError(appContext.getString(R.string.no_internet));
            return;
        }

        ApiClient.getApiService().analyze(request).enqueue(new Callback<AnalyzeResponse>() {
            @Override
            public void onResponse(Call<AnalyzeResponse> call, Response<AnalyzeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(parseError(response));
                }
            }
            @Override
            public void onFailure(Call<AnalyzeResponse> call, Throwable t) {
                callback.onError(appContext.getString(R.string.backend_unavailable));
            }
        });
    }

    private String parseError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                ApiError error = gson.fromJson(response.errorBody().charStream(), ApiError.class);
                if (error != null && error.error != null) {
                    return error.error;
                }
            }
        } catch (Exception ignored) {
            // fall through to the generic message below
        }
        return appContext.getString(R.string.backend_unavailable);
    }

    public LiveData<List<ReportEntity>> observeReports() {
        return db.reportDao().observeAll();
    }

    public void saveReport(ReportEntity report, ApiCallback<Long> callback) {
        ioExecutor.execute(() -> {
            long id = db.reportDao().insert(report);
            callback.onSuccess(id);
        });
    }

    public void deleteReport(ReportEntity report) {
        ioExecutor.execute(() -> db.reportDao().delete(report));
    }

    public void getReportById(long id, ApiCallback<ReportEntity> callback) {
        ioExecutor.execute(() -> {
            ReportEntity report = db.reportDao().getById(id);
            callback.onSuccess(report);
        });
    }

    public String toJson(Object obj) {
        return gson.toJson(obj);
    }

    public AnalyzeResponse responseFromJson(String json) {
        return gson.fromJson(json, AnalyzeResponse.class);
    }

    public LiveData<List<SavedLocationEntity>> observeSavedLocations() {
        return db.savedLocationDao().observeAll();
    }

    public void saveLocation(SavedLocationEntity location) {
        ioExecutor.execute(() -> db.savedLocationDao().insert(location));
    }

    public void deleteSavedLocation(SavedLocationEntity location) {
        ioExecutor.execute(() -> db.savedLocationDao().delete(location));
    }
}