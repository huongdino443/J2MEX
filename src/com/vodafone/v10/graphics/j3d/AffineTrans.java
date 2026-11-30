package com.vodafone.v10.graphics.j3d;

/** VSCL camera transform backed by the shared Mascot Micro3D transform. */
public class AffineTrans extends com.mascotcapsule.micro3d.v3.AffineTrans
{
	public void setViewTrans(Vector3D position, Vector3D look, Vector3D up)
	{
		super.setViewTrans(position, look, up);
	}
}
