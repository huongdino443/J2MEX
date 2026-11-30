package com.vodafone.v10.graphics.j3d;

import java.io.IOException;

/** VSCL figure backed by the shared MBAC model and animation implementation. */
public class Figure extends com.mascotcapsule.micro3d.v3.Figure
{
	public Figure(String resource) throws IOException
	{
		super(resource);
	}

	public void setPosture(ActionTable table, int action, int frame)
	{
		super.setPosture(table, action, frame);
	}

	public void setTexture(Texture texture)
	{
		super.setTexture(texture);
	}
}
