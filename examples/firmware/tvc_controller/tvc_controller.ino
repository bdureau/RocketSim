/*
 * Minimal example of integrating gains_tvc.h (exported by RocketSim) into an
 * Arduino / Teensy / ESP32 flight computer.
 *
 * - Fixed-rate control loop (CONTROL_HZ, identical to the simulation).
 * - Scheduled PID: delta = KP*e + KI*∫e - KD*gyro (derivative on measurement).
 * - Anti-windup through conditional integration, saturation at TVC_MAX_DEFLECTION_DEG.
 * - Actuators locked at neutral when CTRL_OK = 0 (after motor burnout in TVC-only mode).
 *
 * To adapt: IMU reading (imu_read), lift-off detection, servo calibration.
 * This code is an educational starting point, not certified flight software.
 */
#include <Servo.h>
#include "gains_tvc.h"

#define CONTROL_HZ        500
#define SERVO_PITCH_PIN   3
#define SERVO_YAW_PIN     4
#define SERVO_CENTER_US   1500
#define SERVO_US_PER_DEG  10.0f    /* servo arm / gimbal ratio, to be measured on the bench */
#define LIFTOFF_ACCEL_G   1.5f

Servo servoPitch, servoYaw;
float intPitch = 0, intYaw = 0;
uint32_t tLaunchUs = 0;
bool launched = false;

/* Attitude (deg) and angular rates (deg/s) in the body frame.
   e_pitch / e_yaw = rotation needed to return to vertical. */
struct Imu { float ePitch, eYaw, gyroPitch, gyroYaw, accelG; };

Imu imu_read() {
  Imu m = {0, 0, 0, 0, 1.0f};
  /* TODO: gyro/accelerometer fusion (Madgwick, Mahony or quaternion integration). */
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
  GainSet g = gains_lookup(t);           /* table indexed by time (GAIN_SCHEDULE_BY_VELOCITY = 0) */
  float dPitch = 0, dYaw = 0;
  if (g.ok || g.kp != 0.0f) {
    dPitch = pid(m.ePitch, m.gyroPitch, &intPitch, g, dt, TVC_MAX_DEFLECTION_DEG);
    dYaw   = pid(m.eYaw,   m.gyroYaw,   &intYaw,   g, dt, TVC_MAX_DEFLECTION_DEG);
  }
  if (t > MOTOR_BURN_TIME_S) { dPitch = 0; dYaw = 0; }   /* no more thrust: gimbal to neutral */

  servoPitch.writeMicroseconds(SERVO_CENTER_US + (int)(dPitch * SERVO_US_PER_DEG));
  servoYaw.writeMicroseconds(SERVO_CENTER_US + (int)(dYaw * SERVO_US_PER_DEG));
}
