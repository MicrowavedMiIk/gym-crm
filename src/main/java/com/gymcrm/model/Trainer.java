package com.gymcrm.model;

public class Trainer extends User {

    private TrainingType specialization;

    public TrainingType getSpecialization() {
        return specialization;
    }

    public void setSpecialization(TrainingType specialization) {
        this.specialization = specialization;
    }

    public Trainer copy() {
        Trainer copy = new Trainer();
        copyInto(copy);
        copy.specialization = specialization;
        return copy;
    }
}
