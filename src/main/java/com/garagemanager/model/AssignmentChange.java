package com.garagemanager.model;

import java.util.List;

/** Resultat d'une mise a jour des affectations d'une reparation. */
public record AssignmentChange(List<Integer> added, List<Integer> removed) {}
