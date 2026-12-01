package fr.rocketsim.core.mass;

/**
 * Instantaneous mass properties.
 *
 * @param mass total mass (kg)
 * @param cgX  CG position from the nose tip (m)
 * @param ixx  roll inertia (kg.m²)
 * @param iyy  pitch inertia about the CG (kg.m²)
 * @param izz  yaw inertia about the CG (kg.m²) (= iyy for an axisymmetric rocket)
 */
public record MassProperties(double mass, double cgX, double ixx, double iyy, double izz) {
}
