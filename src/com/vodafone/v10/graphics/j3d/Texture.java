package com.vodafone.v10.graphics.j3d;

import java.io.IOException;

/** VSCL texture backed by the shared Micro3D bitmap decoder. */
public class Texture extends com.mascotcapsule.micro3d.v3.Texture
{
	public Texture(String resource, boolean forModel) throws IOException
	{
		super(resource, forModel);
	}
}
