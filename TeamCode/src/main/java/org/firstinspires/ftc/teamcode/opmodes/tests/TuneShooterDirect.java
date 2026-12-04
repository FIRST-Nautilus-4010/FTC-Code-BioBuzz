package org.firstinspires.ftc.teamcode.opmodes.tests;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * TEST A - SHOOTER DIRECTO.
 * El motor se crea AQUÍ. No usa ShooterSubsystem, ShooterIo ni Constants: todo lo ajustable vive en
 * esta clase. Sirve para descartar que el problema esté en la lógica del subsystem.
 *
 *   A (mantener) = PID de velocidad a "vel" RPM   (mismo cálculo que ShooterSubsystem)
 *   B (mantener) = lazo abierto a "openLoopPower" (1.0 = potencia máxima, sin PID)
 *   Nada = motor apagado
 */
@TeleOp(name = "Test | Shooter Directo", group = "Test")
@Config
public class TuneShooterDirect extends OpMode {

    private DcMotorEx shooter;
    private VoltageSensor battery;
    private Telemetry dashboardTelemetry;

    // ---------- Dashboard ----------
    public static double vel = 5000;            // RPM objetivo del flywheel
    public static double openLoopPower = 1.0;
    public static double ticksPerRev = 28;
    public static double ratio = 1;           // rpm flywheel = rpm motor / ratio
    public static double kV = 0.0021;           // volts por RPM
    public static double kP = 0.004;            // volts por RPM de error
    public static double kI = 0.0;
    public static boolean reversed = false;      // se aplica al presionar INIT

    private double integral = 0;
    private long lastNanos = 0;

    @Override
    public void init() {
        shooter = hardwareMap.get(DcMotorEx.class, "shooter");
        battery = hardwareMap.voltageSensor.iterator().next();
        dashboardTelemetry = FtcDashboard.getInstance().getTelemetry();

        shooter.setDirection(reversed ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
    }

    @Override
    public void loop() {
        double tps = shooter.getVelocity();                          // ticks por segundo (crudo)
        double rpm = tps * 60.0 / (ticksPerRev * ratio);             // RPM del flywheel
        double volts = battery.getVoltage();

        double power = 0;
        boolean openLoop = false;

        // A -> velocity mode:  volts = kV*objetivo + kP*error + kI*∫error ;  power = volts / batería
        if (gamepad1.a) {
            long now = System.nanoTime();
            double dt = lastNanos == 0 ? 0 : (now - lastNanos) / 1e9;
            lastNanos = now;

            double error = vel - rpm;
            integral += error * dt;
            if (kI > 0) {
                double max = 2.0 / kI;                               // anti-windup: la parte I aporta máx 2 V
                integral = Math.max(-max, Math.min(max, integral));
            }

            double needed = kV * vel + kP * error + kI * integral;
            power = Math.max(0, Math.min(1, needed / volts));
        } else {
            integral = 0;
            lastNanos = 0;
        }

        // B -> open loop
        if (gamepad1.b) {
            power = openLoopPower;
            openLoop = true;
        }

        shooter.setPower(power);

        dashboardTelemetry.addData("mode", openLoop ? "OPEN LOOP" : (gamepad1.a ? "PID" : "OFF"));
        dashboardTelemetry.addData("target rpm", vel);
        dashboardTelemetry.addData("rpm", rpm);
        dashboardTelemetry.addData("error rpm", vel - rpm);
        dashboardTelemetry.addData("tps (ticks/s)", tps);
        dashboardTelemetry.addData("power", power);
        dashboardTelemetry.addData("battery V", volts);
        dashboardTelemetry.addData("kV / kP / kI (leídos)", kV + " / " + kP + " / " + kI);
        dashboardTelemetry.addData("V/rpm (solo con B)", (openLoop && rpm > 100) ? power * volts / rpm : 0);
        dashboardTelemetry.update();
    }

    @Override
    public void stop() {
        shooter.setPower(0);
    }
}
