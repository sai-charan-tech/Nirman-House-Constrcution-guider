package com.nirman.app.models;

public class AnalysisStep {

    public enum State { PENDING, ANALYZING, COMPLETED, WARNING, FAILED }

    public final String label;
    public State state;

    public AnalysisStep(String label, State state) {
        this.label = label;
        this.state = state;
    }
}
