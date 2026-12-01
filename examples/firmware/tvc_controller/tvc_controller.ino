/*
 * Exemple minimal d'intégration de gains_tvc.h (exporté par RocketSim) dans un
 * ordinateur de vol Arduino / Teensy / ESP32.
 *
 * - Boucle de contrôle à fréquence fixe (CONTROL_HZ, identique à la simulation).
 * - PID séquencé : delta = KP*e + KI*∫e - KD*gyro (dérivée sur la mesure).
 * - Anti-windup par intégration conditionnelle, saturation à TVC_MAX_DEFLECTION_DEG.
 * - Actionneurs verrouillés au neutre quand CTRL_OK = 0 (après extinction moteur en TVC seul).
 *
 * À adapter : lecture IMU (imu_read), détection du décollage, calibration des servos.
 * Ce code est un point de départ pédagogique, pas un logiciel de vol certifié.
 */
#include <Servo.h>
#include "gains_tvc.h"

#define CONTROL_HZ        500
#define SERVO_PITCH_PIN   3
#define SERVO_YAW_PIN     4
#define SERVO_CENTER_US   1500
#define SERVO_US_PER_DEG  10.0f    /* rapport bras servo / cardan à mesurer sur banc */
#define LIFTOFF_ACCEL_G   1.5f

Servo servoPitch, servoYaw;
float intPitch = 0, intYaw = 0;
uint32_t tLaunchUs = 0;
bool launched = false;

/* Attitude (deg) et vitesses angulaires (deg/s) dans le repère corps.
   e_pitch / e_yaw = rotation nécessaire pour revenir à la verticale. */
struct Imu { float ePitch, eYaw, gyroPitch, gyroYaw, accelG; };

Imu imu_read() {
  Imu m = {0, 0, 0, 0, 1.0f};
  /* TODO : fusion gyro/accéléro (Madgwick, Mahony ou intégration de quaternion). */
  return m;
}

static float pid(float e, float gyro, float *integ, const GainSet &g, float dt, float lim) {
  float u_noi = g.kp * e - g.kd * gyro;
  float cand = *integ + e * dt;
  float u_try = u_noi + g.ki * cand;
  bool sat = fabsf(u_try) > lim && (u_try * e) > 0;
  if (!sat) *integ = constrain(cand, -10.0f, 10.0f);    /* deg.s */
  return constrain(u_noi + g.ki * (*integ), -lim, lim);
}

void setup() {
  servoPitch.attach(SERVO_PITCH_PIN);
  servoYaw.attach(SERVO_YAW_PIN);
  servoPitch.writeMicroseconds(SERVO_CENTER_US);
  servoYaw.writeMicroseconds(SERVO_CENTER_US);
}

void loop() {
  static uint32_t next = micros();
  const uint32_t periodUs = 1000000UL / CONTROL_HZ;
  if ((int32_t)(micros() - next) < 0) return;
  next += periodUs;
  const float dt = 1.0f / CONTROL_HZ;

  Imu m = imu_read();
  if (!launched && m.accelG > LIFTOFF_ACCEL_G) { launched = true; tLaunchUs = micros(); }
  if (!launched) return;

  float t = (micros() - tLaunchUs) * 1e-6f;
  GainSet g = gains_lookup(t);           /* table indexée par le temps (GAIN_SCHEDULE_BY_VELOCITY = 0) */
  float dPitch = 0, dYaw = 0;
  if (g.ok || g.kp != 0.0f) {
    dPitch = pid(m.ePitch, m.gyroPitch, &intPitch, g, dt, TVC_MAX_DEFLECTION_DEG);
    dYaw   = pid(m.eYaw,   m.gyroYaw,   &intYaw,   g, dt, TVC_MAX_DEFLECTION_DEG);
  }
  if (t > MOTOR_BURN_TIME_S) { dPitch = 0; dYaw = 0; }   /* plus de poussée : cardan au neutre */

  servoPitch.writeMicroseconds(SERVO_CENTER_US + (int)(dPitch * SERVO_US_PER_DEG));
  servoYaw.writeMicroseconds(SERVO_CENTER_US + (int)(dYaw * SERVO_US_PER_DEG));
}
