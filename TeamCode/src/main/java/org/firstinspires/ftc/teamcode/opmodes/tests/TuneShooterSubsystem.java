package org.firstinspires.ftc.teamcode.opmodes.tests;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.subsystems.shooter.ShooterSubsystem;
import org.firstinspires.ftc.teamcode.utils.Constants;

/**
 * TEST B - SHOOTER CON SUBSYSTEM.
 * Misma estructura y mismos botones que el Test A, pero usando el ShooterSubsystem REAL
 * (ShooterIo + Constants). Compara los dos:
 *   - Si A llega a la velocidad y B no  -> el problema está en el subsystem / Constants.
 *   - Si los dos se comportan igual     -> el problema es el motor, la mecánica o las ganancias.
 *
 *   A (mantener) = ShooterSubsystem a "vel" RPM    B (mantener) = lazo abierto a "openLoopPower"
 * Las ganancias (kV, kP, kI, ratio...) se editan en Dashboard -> Constants.
 */
@TeleOp(name = "Test | Shooter con Subsystem", group = "Test")
@Config
public class TuneShooterSubsystem extends OpMode {

    private ShooterSubsystem shooter;
    private Telemetry dashboardTelemetry;

    public static double vel = 3200;
    public static double openLoopPower = 1.0;

    @Override
    public void init() {
        shooter = new ShooterSubsystem();
        shooter.init(hardwareMap);
        dashboardTelemetry = FtcDashboard.getInstance().getTelemetry();
    }

    @Override
    public void loop() {
        // A -> velocity mode (el subsystem calcula el PID)
        shooter.setTargetRpm(gamepad1.a ? vel : 0);
        shooter.periodic();

        // B -> open loop (pisa lo que puso el subsystem, igual que en el Test A)
        boolean openLoop = gamepad1.b;
        if (openLoop) shooter.io.setPower(openLoopPower);

        double tps = shooter.io.getTicksPerSecond();
        double rpmRaw = shooter.io.getRpm();
        double volts = shooter.io.getBatteryVoltage();

        dashboardTelemetry.addData("mode", openLoop ? "OPEN LOOP" : (gamepad1.a ? "PID" : "OFF"));
        dashboardTelemetry.addData("target rpm", shooter.getTargetRpm());
        dashboardTelemetry.addData("rpm (filtrada)", shooter.getRpm());
        dashboardTelemetry.addData("rpm (cruda)", rpmRaw);
        dashboardTelemetry.addData("error rpm", shooter.getTargetRpm() - shooter.getRpm());
        dashboardTelemetry.addData("tps (ticks/s)", tps);
        dashboardTelemetry.addData("battery V", volts);
        dashboardTelemetry.addData("kV / kP / kI (leídos)",
                Constants.SHOOTER_KV + " / " + Constants.SHOOTER_KP + " / " + Constants.SHOOTER_KI);
        dashboardTelemetry.addData("ticks/rev x ratio (leídos)",
                Constants.SHOOTER_TICKS_PER_REV + " x " + Constants.SHOOTER_RATIO);
        dashboardTelemetry.addData("ready", shooter.isReady());
        dashboardTelemetry.update();
    }

    @Override
    public void stop() {
        shooter.halt();
    }
}
