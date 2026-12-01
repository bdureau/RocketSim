package fr.rocketsim.core.mass;

/**
 * Propriétés massiques instantanées.
 *
 * @param mass masse totale (kg)
 * @param cgX  position du CG depuis la pointe (m)
 * @param ixx  inertie de roulis (kg.m²)
 * @param iyy  inertie de tangage autour du CG (kg.m²)
 * @param izz  inertie de lacet autour du CG (kg.m²) (= iyy pour une fusée axisymétrique)
 */
public record MassProperties(double mass, double cgX, double ixx, double iyy, double izz) {
}
