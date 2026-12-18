package com.gymcrm.model;

import java.time.LocalDate;

public class Training implements Identifiable {

    private Long id;
    private Long traineeId;
    private Long trainerId;
    private String trainingName;
    private TrainingType trainingType;
    private LocalDate trainingDate;
    private int durationMinutes;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public Long getTraineeId() {
        return traineeId;
    }

    public void setTraineeId(Long traineeId) {
        this.traineeId = traineeId;
    }

    public Long getTrainerId() {
        return trainerId;
    }

    public void setTrainerId(Long trainerId) {
        this.trainerId = trainerId;
    }

    public String getTrainingName() {
        return trainingName;
    }

    public void setTrainingName(String trainingName) {
        this.trainingName = trainingName;
    }

    public TrainingType getTrainingType() {
        return trainingType;
    }

    public void setTrainingType(TrainingType trainingType) {
        this.trainingType = trainingType;
    }

    public LocalDate getTrainingDate() {
        return trainingDate;
    }

    public void setTrainingDate(LocalDate trainingDate) {
        this.trainingDate = trainingDate;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Training copy() {
        Training copy = new Training();
        copy.id = id;
        copy.traineeId = traineeId;
        copy.trainerId = trainerId;
        copy.trainingName = trainingName;
        copy.trainingType = trainingType;
        copy.trainingDate = trainingDate;
        copy.durationMinutes = durationMinutes;
        return copy;
    }

    @Override
    public String toString() {
        return "Training{id=" + id + ", name=" + trainingName + ", type=" + trainingType
                + ", traineeId=" + traineeId + ", trainerId=" + trainerId
                + ", date=" + trainingDate + ", minutes=" + durationMinutes + "}";
    }
}
