package dev.bscit.unified_wind.api;

import dev.bscit.unified_wind.UnifiedWind;
import org.joml.Vector3d;
import org.joml.Vector3f;

public class WindData
{
    private final Vector3d velocity;

    public WindData(Vector3d velocity)
    {
        this.velocity = velocity;
    }

    public WindData()
    {
        this(new Vector3d(0, 0, 0));
    }

    public Vector3d getVelocity()
    {
        return velocity;
    }

    public Vector3f getVelocityAsFloat()
    {
        return new Vector3f((float)velocity.x, (float)velocity.y, (float)velocity.z);
    }

    public double getPlanarDirection()
    {
        return UnifiedWind.getAngle(velocity.x, velocity.z);
    }

    public double getPlanarStrength()
    {
        var vel = velocity;
        vel.y = 0;
        return vel.length();
    }

    public double getX()
    {
        return velocity.x;
    }

    public double getY()
    {
        return velocity.y;
    }

    public double getZ()
    {
        return velocity.z;
    }
}
