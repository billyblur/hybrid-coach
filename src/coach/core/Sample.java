package coach.core;

/** What the car said at one moment. NaN or -1: the car didn't say. */
public final class Sample {
    public double t;                    // seconds, of a clock that only runs forward
    public boolean ready;               // READY: the hybrid system is on
    public double speed = Double.NaN;   // km/h
    public int mode = -1;               // HEV_SYSTEM_MODE
    public int motor = -1;              // ELECTRIC_MOTOR_USAGE, 0 to about 28
    public double soc = Double.NaN;     // battery %, in steps of 0.5
    public double pedal = Double.NaN;   // %
    public double accel = Double.NaN;   // g, forward is positive
    public int fci = -1, sync = -1;     // the car's own average for the last 2.5 minutes (tenths of L/100 km) and its counter
    public double odo = Double.NaN;     // km
    public double level = Double.NaN;   // the tank gauge, in the car's own steps
    public int v12 = -1;                // the 12 V battery's charge, %
    public int park = -1;               // 1 in Park, 0 in another gear
    public int camera = -1;             // 1 in reverse, 2 a camera shows without it, 0 neither, -1 the car doesn't say
    public int look = -1;               // which look the instrument screen has: 101 to 104 its themes, 0 to 14 the drive mode it goes by, -1 not said
    public int drive = -1;              // the drive mode, as the car numbers it
    public int night = -1;              // 1 with the lights on, 0 without
    public double coolant = Double.NaN; // the engine's coolant, C
    public int rpm = -1;                // of the engine
    public int climate = -1, fan = -1, ac = -1; // 1 on, 0 off; the fan's step
    public double temp = Double.NaN;    // what the driver's side is set to, C; LO reads 14.5 and HI 141
}
