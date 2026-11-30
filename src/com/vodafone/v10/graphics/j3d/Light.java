package com.vodafone.v10.graphics.j3d;

/** VSCL light backed by the shared Micro3D lighting implementation. */
public class Light extends com.mascotcapsule.micro3d.v3.Light
{
	public Light()
	{
		super(new com.mascotcapsule.micro3d.v3.Vector3D(), 0, 0);
	}

	public void setDirection(Vector3D direction)
	{
		super.setDirection(direction);
	}
}
