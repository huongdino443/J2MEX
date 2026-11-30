package com.vodafone.v10.system.device;

/**
 * Minimal VSCL device-control surface for MIDlets running on the Android host.
 * Device-specific keypad state and feature activation are not exposed by the host.
 */
public final class DeviceControl
{
	private static final DeviceControl DEFAULT = new DeviceControl();

	private DeviceControl()
	{
	}

	public static DeviceControl getDefaultDeviceControl()
	{
		return DEFAULT;
	}

	public boolean setDeviceActive(int feature, boolean active)
	{
		return false;
	}

	public int getDeviceState(int feature)
	{
		return 0;
	}
}
