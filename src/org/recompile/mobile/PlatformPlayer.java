/*
	This file is part of FreeJ2ME.

	FreeJ2ME is free software: you can redistribute it and/or modify
	it under the terms of the GNU General Public License as published by
	the Free Software Foundation, either version 3 of the License, or
	(at your option) any later version.

	FreeJ2ME is distributed in the hope that it will be useful,
	but WITHOUT ANY WARRANTY; without even the implied warranty of
	MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
	GNU General Public License for more details.

	You should have received a copy of the GNU General Public License
	along with FreeJ2ME.  If not, see http://www.gnu.org/licenses/
*/
package org.recompile.mobile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.IOException;
import java.util.Vector;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequencer;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;

import javax.microedition.media.Control;
import javax.microedition.media.Controllable;
import javax.microedition.lcdui.Canvas;
import javax.microedition.media.control.VideoControl;

public class PlatformPlayer implements Player
{

	private String contentType = "";

	private audioplayer player;

	private volatile int state = Player.UNREALIZED;
	private static volatile PlatformPlayer activeRemoteVolumePlayer;

private volatile long duration = Player.TIME_UNKNOWN;
	private volatile long lastStateApiDiagnosticNanos;
	private volatile long lastMediaApiDiagnosticNanos;

	private Vector<PlayerListener> listeners;

	private Control[] controls;
	private VideoControlImpl videoControl;

public PlatformPlayer(InputStream stream, String type) throws IOException
	{
		listeners = new Vector<PlayerListener>();
		contentType = type == null ? "" : type;
		boolean androidRemote = Mobile.sound && AudioBridge.isAvailable();
		initializeControls(androidRemote && isVideoSource(contentType));

if(Mobile.sound && AudioBridge.isAvailable())
{
player = new remotePlayer(stream);
}
else if(Mobile.sound == false)
		{
			player = new audioplayer();
		}
		else
		{
if(contentType.equalsIgnoreCase("audio/mid") || contentType.equalsIgnoreCase("audio/midi") || contentType.equalsIgnoreCase("sp-midi") || contentType.equalsIgnoreCase("audio/spmidi"))
			{
				player = new midiPlayer(stream);
			}
else if(contentType.equalsIgnoreCase("audio/x-wav") || contentType.equalsIgnoreCase("audio/wav"))
			{
				player = new wavPlayer(stream);
			}
			else if (type.equalsIgnoreCase("")) /* If the stream doesn't have an accompanying type, try everything we can to try and load it */
			{
				try 
				{
					final byte[] tryStream = new byte[stream.available()];
					readInputStreamData(stream, tryStream, 0, stream.available());

					System.out.println("Received no explicit audio type. Trying to load as MIDI, and if it fails, WAV.");
					/* Try loading it as a MIDI file first */
					try { player = new midiPlayer(new ByteArrayInputStream(tryStream)); } 
					catch (Exception e) { }
					
					/* If that doesn't work, try as WAV next, if it still doesn't work, we have no other players to try */
					try { player = new wavPlayer(new ByteArrayInputStream(tryStream)); }
					catch (Exception e)
					{
						System.out.println("No Player For: "+contentType);
						player = new audioplayer();
					}
				}
				catch (IOException e)
				{
					System.out.println("Couldn't read input stream: " + e.getMessage());
				}

			}
			else /* TODO: Implement a player for amr and mpeg audio types */
			{
				System.out.println("No Player For: "+contentType);
				player = new audioplayer();
			}
		}
		controls[0] = new volumeControl();
		controls[1] = new tempoControl();
		controls[2] = new midiControl();
		controls[3] = new toneControl();

		//System.out.println("media type: "+type);
	}

public PlatformPlayer(String locator) throws javax.microedition.media.MediaException
	{
		listeners = new Vector<PlayerListener>();
		boolean androidRemote = Mobile.sound && AudioBridge.isAvailable();
		if (androidRemote && isVideoSource(locator))
			contentType = inferVideoContentType(locator);
		initializeControls(androidRemote && isVideoSource(locator));
if(Mobile.sound && AudioBridge.isAvailable())
{
try { player = new remotePlayer(locator); }
catch (IOException error) { throw new javax.microedition.media.MediaException(error.toString()); }
}
else
{
player = new audioplayer();
}
		controls[0] = new volumeControl();
		controls[1] = new tempoControl();
		controls[2] = new midiControl();
		controls[3] = new toneControl();
		System.out.println("Player locator: "+locator);
	}

	private void initializeControls(boolean includeVideoControl)
	{
		controls = new Control[includeVideoControl ? 5 : 4];
		controls[0] = new volumeControl();
		controls[1] = new tempoControl();
		controls[2] = new midiControl();
		controls[3] = new toneControl();
		if (includeVideoControl)
		{
			videoControl = new VideoControlImpl();
			controls[4] = videoControl;
		}
	}

	private static boolean isVideoSource(String sourceOrType)
	{
		if (sourceOrType == null) return false;
		String value = sourceOrType.trim().toLowerCase(java.util.Locale.ROOT);
		int parameter = value.indexOf(';');
		if (parameter >= 0) value = value.substring(0, parameter).trim();
		if (value.startsWith("video/")) return true;
		int query = value.indexOf('?');
		if (query >= 0) value = value.substring(0, query);
		int fragment = value.indexOf('#');
		if (fragment >= 0) value = value.substring(0, fragment);
		return value.endsWith(".mp4") || value.endsWith(".m4v")
				|| value.endsWith(".3gp") || value.endsWith(".webm");
	}

	private static String inferVideoContentType(String locator)
	{
		if (locator == null) return "";
		String value = locator.toLowerCase(java.util.Locale.ROOT);
		int query = value.indexOf('?');
		if (query >= 0) value = value.substring(0, query);
		if (value.endsWith(".3gp")) return "video/3gpp";
		if (value.endsWith(".webm")) return "video/webm";
		return "video/mp4";
	}


	public void close()
	{
		if(state == Player.CLOSED) return;
		if (videoControl != null) videoControl.closeControl();
		if(player instanceof remotePlayer)
		{
			remotePlayer remote = (remotePlayer)player;
			final PlayerListener[] snapshot = listenerSnapshot();
			state = Player.CLOSED;
			if(snapshot.length > 0)
				AudioBridge.dispatchPlayerCloseCallback(remote.id,
						() -> notifyListeners(snapshot, PlayerListener.CLOSED, null));
			remote.close();
			return;
		}
		try
		{
			player.stop();
			player.close();
			state = Player.CLOSED;
			notifyListeners(PlayerListener.CLOSED, null);	
		}
		catch (Exception e) { }
		state = Player.CLOSED;	
	}

	public int getState()
	{
if(!(player instanceof remotePlayer) && player.isRunning()==false)
		{
			state = Player.PREFETCHED;
		}
		logRemoteApiSample("getState", state, true);
		return state;
	}

	public void start()
	{
		logRemoteApiSample("start", state, false);
		//System.out.println("Play "+contentType);
		try
		{
			if(player instanceof remotePlayer && state < Player.PREFETCHED)
			{
				prefetch();
				if(state < Player.PREFETCHED) return;
			}
			player.start();
		}
		catch (Exception e) {  }
	}

	public void stop()
	{
		logRemoteApiSample("stop", state, false);
		//System.out.println("Stop "+contentType);
		try
		{
			player.stop();
		}
		catch (Exception e) { }
	}

	public synchronized void addPlayerListener(PlayerListener playerListener)
	{
		if(playerListener != null && !listeners.contains(playerListener))
			listeners.add(playerListener);
	}

	public synchronized void removePlayerListener(PlayerListener playerListener)
	{
		listeners.remove(playerListener);
	}

	private void notifyListeners(String event, Object eventData)
	{
		notifyListeners(listenerSnapshot(), event, eventData);
	}

	private synchronized PlayerListener[] listenerSnapshot()
	{
		return listeners.toArray(new PlayerListener[listeners.size()]);
	}

	private void notifyListeners(PlayerListener[] snapshot, String event, Object eventData)
	{
		if(player instanceof remotePlayer)
		{
			remotePlayer remote = (remotePlayer)player;
			System.out.println("[audio-lifecycle] listener player=" + remote.id
					+ " event=" + event + " state=" + state
					+ " count=" + snapshot.length
					+ " owner=" + AudioBridge.activeSharedFilePlayerId());
		}
		for(PlayerListener listener : snapshot)
		{
			try
			{
				listener.playerUpdate(this, event, eventData);
			}
			catch(Throwable error)
			{
				System.err.println("MMAPI PlayerListener failed during " + event);
				error.printStackTrace();
			}
		}
	}

	public void deallocate()
	{
		stop();
		if (videoControl != null) videoControl.hideForRelease();
		player.deallocate();
		state = player instanceof remotePlayer ? Player.UNREALIZED : Player.CLOSED;
	}

public String getContentType() { return contentType; }

public long getDuration() { return player instanceof remotePlayer ? duration : Player.TIME_UNKNOWN; }

	public long getMediaTime()
	{
		long mediaTime = player.getMediaTime();
		logRemoteApiSample("getMediaTime", mediaTime, true);
		return mediaTime;
	}

	public void prefetch()
	{
		if (player instanceof remotePlayer)
		{
			remotePlayer remote = (remotePlayer)player;
			try
			{
				remote.recreateIfNeeded();
			}
			catch (IOException error)
			{
				state = Player.REALIZED;
				notifyListeners(PlayerListener.ERROR, error.toString());
				return;
			}
			if (!listeners.isEmpty())
			{
				state = remote.awaitPrepared(8000L) ? Player.PREFETCHED : Player.REALIZED;
				return;
			}
		}
		state = Player.PREFETCHED;
	}

	public void realize() { state = Player.REALIZED; }

public void setLoopCount(int count) { player.setLoopCount(count); }

public long setMediaTime(long now)
{
	logRemoteApiSample("setMediaTime", now, false);
	long actual = player.setMediaTime(now);
	logRemoteApiSample("setMediaTime-result", actual, false);
	return actual;
}

	private void logRemoteApiSample(String operation, long value, boolean throttled)
	{
		if(!(player instanceof remotePlayer)) return;
		remotePlayer remote = (remotePlayer)player;
		long now = System.nanoTime();
		if(throttled)
		{
			if("getState".equals(operation))
			{
				if(now - lastStateApiDiagnosticNanos < 1_000_000_000L) return;
				lastStateApiDiagnosticNanos = now;
			}
			else
			{
				if(now - lastMediaApiDiagnosticNanos < 1_000_000_000L) return;
				lastMediaApiDiagnosticNanos = now;
			}
		}
		System.out.println("[audio-api] op=" + operation + " player=" + remote.id
				+ " value=" + value + " state=" + state
				+ " running=" + remote.running + " startRequested=" + remote.startRequested
				+ " owner=" + AudioBridge.activeSharedFilePlayerId()
				+ " thread=" + Thread.currentThread().getName());
	}

	private void updateVolume(int level, boolean muted)
	{
		if(player instanceof remotePlayer)
		{
			((remotePlayer)player).updateVolume(level, muted);
		}
	}

	public static int activeRemoteVolumeLevel()
	{
		PlatformPlayer active = activeRemoteVolumePlayer;
		if (active == null || active.controls == null || active.controls.length == 0
				|| !(active.controls[0] instanceof PlatformPlayer.volumeControl)) return -1;
		return ((PlatformPlayer.volumeControl)active.controls[0]).getLevel();
	}

	public static boolean adjustActiveRemoteVolume(int delta)
	{
		PlatformPlayer active = activeRemoteVolumePlayer;
		if (active == null || active.controls == null || active.controls.length == 0
				|| !(active.controls[0] instanceof PlatformPlayer.volumeControl)) return false;
		volumeControl volume = (volumeControl)active.controls[0];
		volume.setLevel(volume.getLevel() + delta);
		return true;
	}

	// Controllable interface //

	public Control getControl(String controlType)
	{
		if (controlType == null) return null;
		if(controlType.equals("VolumeControl")) { return controls[0]; }
		if(controlType.equals("TempoControl")) { return controls[1]; }
		if(controlType.equals("MIDIControl")) { return controls[2]; }
		if(controlType.equals("ToneControl")) { return controls[3]; }
		if(controlType.equals("javax.microedition.media.control.VolumeControl")) { return controls[0]; }
		if(controlType.equals("javax.microedition.media.control.TempoControl")) { return controls[1]; }
		if(controlType.equals("javax.microedition.media.control.MIDIControl")) { return controls[2]; }
		if(controlType.equals("javax.microedition.media.control.ToneControl")) { return controls[3]; }
		if(controlType.equals("javax.microedition.media.ToneControl")) { return controls[3]; }
		if(videoControl != null && (controlType.equals("VideoControl")
				|| controlType.equals("javax.microedition.media.control.VideoControl")))
			return videoControl;
		return null;
	}

	public Control[] getControls()
	{
		return controls;
	}

	private final class VideoControlImpl implements VideoControl
	{
		private int mode;
		private int x;
		private int y;
		private int width;
		private int height;
		private int canvasWidth;
		private int canvasHeight;
		private int sourceWidth;
		private int sourceHeight;
		private boolean fullScreen;
		private boolean visible;

		@Override public synchronized Object initDisplayMode(int requestedMode, Object target)
		{
			if (requestedMode != VideoControl.USE_DIRECT_VIDEO)
				throw new IllegalArgumentException("Only direct video display is supported");
			mode = requestedMode;
			if (target instanceof Canvas)
			{
				Canvas canvas = (Canvas)target;
				canvasWidth = Math.max(1, canvas.getWidth());
				canvasHeight = Math.max(1, canvas.getHeight());
			}
			else if (target == null && Mobile.getPlatform() != null)
			{
				canvasWidth = Math.max(1, Mobile.getPlatform().lcdWidth);
				canvasHeight = Math.max(1, Mobile.getPlatform().lcdHeight);
			}
			else
			{
				throw new IllegalArgumentException("Direct video target must be a Canvas or null");
			}
			if (width <= 0) width = canvasWidth;
			if (height <= 0) height = canvasHeight;
			publishState();
			return null;
		}

		@Override public synchronized void setDisplayLocation(int displayX, int displayY)
		{
			x = displayX;
			y = displayY;
			publishState();
		}

		@Override public synchronized void setDisplaySize(int displayWidth, int displayHeight)
		{
			if (displayWidth <= 0 || displayHeight <= 0)
				throw new IllegalArgumentException("Video display size must be positive");
			width = displayWidth;
			height = displayHeight;
			publishState();
		}

		@Override public synchronized void setDisplayFullScreen(boolean enabled)
		{
			fullScreen = enabled;
			publishState();
		}

		@Override public synchronized void setVisible(boolean enabled)
		{
			visible = enabled;
			publishState();
		}

		@Override public synchronized int getDisplayX() { return fullScreen ? 0 : x; }
		@Override public synchronized int getDisplayY() { return fullScreen ? 0 : y; }
		@Override public synchronized int getDisplayWidth() {
			return fullScreen ? canvasWidth : width;
		}
		@Override public synchronized int getDisplayHeight() {
			return fullScreen ? canvasHeight : height;
		}
		@Override public synchronized int getSourceWidth() { return sourceWidth; }
		@Override public synchronized int getSourceHeight() { return sourceHeight; }

		@Override public byte[] getSnapshot(String imageType) { return null; }

		private synchronized void setSourceSize(int newWidth, int newHeight)
		{
			sourceWidth = Math.max(0, newWidth);
			sourceHeight = Math.max(0, newHeight);
		}

		private synchronized void publishState()
		{
			if (mode != VideoControl.USE_DIRECT_VIDEO
					|| !(player instanceof remotePlayer)) return;
			remotePlayer remote = (remotePlayer)player;
			if (remote.closed || remote.deallocated) return;
			AudioBridge.videoControl(remote.id, mode, x, y, width, height,
					canvasWidth, canvasHeight, fullScreen, visible);
		}

		private synchronized void hideForRelease()
		{
			if (mode == VideoControl.USE_DIRECT_VIDEO && player instanceof remotePlayer)
			{
				remotePlayer remote = (remotePlayer)player;
				AudioBridge.videoControl(remote.id, mode, x, y, width, height,
						canvasWidth, canvasHeight, fullScreen, false);
			}
		}

		private synchronized void closeControl()
		{
			if (mode == VideoControl.USE_DIRECT_VIDEO && player instanceof remotePlayer)
			{
				remotePlayer remote = (remotePlayer)player;
				AudioBridge.videoControl(remote.id, 0, 0, 0, 0, 0,
						canvasWidth, canvasHeight, false, false);
			}
			visible = false;
			mode = 0;
		}
	}

	/* Read 'n' Bytes from the InputStream. Used by IMA ADPCM decoder as well. */
	public static void readInputStreamData(InputStream input, byte[] output, int offset, int nBytes) throws IOException 
	{
		int end = offset + nBytes;
		while(offset < end) 
		{
			int read = input.read(output, offset, end - offset);
			if(read < 0) throw new java.io.EOFException();
			offset += read;
		}
	}

	// Players //

	private class audioplayer
	{
		public void start() {  }
		public void stop() {  }
public void close() { }
		public void setLoopCount(int count) {  }
		public long setMediaTime(long now) { return now; }
		public long getMediaTime() { return 0; }
		public boolean isRunning() { return false; }
		public void deallocate() {  }
	}

private class remotePlayer extends audioplayer implements AudioBridge.Listener
{
private final int id;
private final Object preparationLock = new Object();
private volatile boolean running;
private volatile boolean startRequested;
private volatile boolean closed;
private volatile boolean deallocated;
private volatile boolean prepared;
private volatile boolean preparationFailed;
private volatile boolean completed;
private volatile boolean stopRequested;
private String preparationError;
private volatile long mediaPosition;
private volatile long positionTimestamp;
private volatile long pendingSeekPosition = -1L;
private int loopCount = 1;
private volatile int volumeLevel = 100;
private volatile boolean muted;

remotePlayer(InputStream stream) throws IOException
{
id = AudioBridge.createPlayer(stream, contentType, this);
AudioBridge.volume(id, 100, false);
}

remotePlayer(String locator) throws IOException
{
id = AudioBridge.createPlayer(locator, this);
AudioBridge.volume(id, 100, false);
}

public void start()
{
	synchronized(PlatformPlayer.this)
	{
		if(closed || preparationFailed) return;
		if(state == Player.STARTED && (running || startRequested)) return;
		try
		{
			recreateIfNeeded();
		}
		catch(IOException error)
		{
			startRequested = false;
			state = Player.PREFETCHED;
			AudioBridge.dispatchPlayerCallback(id, this, () ->
					notifyListeners(PlayerListener.ERROR, error.toString()));
			return;
		}
		AudioBridge.markPlayerStarting(id);
		activeRemoteVolumePlayer = PlatformPlayer.this;
		if(completed)
		{
			mediaPosition = 0L;
			positionTimestamp = 0L;
			completed = false;
		}
		if(toneSequence != null) AudioBridge.toneSequence(id, toneSequence);
		startRequested = true;
		running = true;
		positionTimestamp = System.nanoTime();
		state = Player.STARTED;
		final long startedAt = getMediaTime();
final PlayerListener[] startedListeners = listenerSnapshot();
		AudioBridge.dispatchPlayerCallback(id, this, () -> {
			if (AudioBridge.isCurrentSharedFilePlayer(id))
notifyListeners(startedListeners, PlayerListener.STARTED, Long.valueOf(startedAt));
			else
				System.out.println("[audio-lifecycle] suppress player=" + id
						+ " event=started owner=" + AudioBridge.activeSharedFilePlayerId());
		});
	}
	AudioBridge.command(AudioBridge.START, id);
}

private void recreateIfNeeded() throws IOException
{
if(closed || !deallocated) return;
synchronized(preparationLock)
{
prepared = false;
preparationFailed = false;
preparationError = null;
}
deallocated = false;
AudioBridge.recreatePlayer(id, this);
if(videoControl != null) videoControl.publishState();
AudioBridge.volume(id, volumeLevel, muted);
AudioBridge.loop(id, loopCount);
if(mediaPosition > 0L) AudioBridge.seek(id, mediaPosition);
}

private boolean awaitPrepared(long timeoutMillis)
{
if(prepared) return true;
if(listeners.isEmpty()) return true;
long deadline = System.nanoTime() + timeoutMillis * 1000000L;
String failure = null;
boolean reportFailure = false;
synchronized(preparationLock)
{
while(!prepared && !preparationFailed && !closed && !deallocated)
{
long remainingNanos = deadline - System.nanoTime();
if(remainingNanos <= 0L)
{
preparationFailed = true;
preparationError = "Timed out waiting for Android audio preparation";
reportFailure = true;
break;
}
try
{
long millis = remainingNanos / 1000000L;
int nanos = (int)(remainingNanos % 1000000L);
preparationLock.wait(millis, nanos);
}
catch(InterruptedException error)
{
Thread.currentThread().interrupt();
preparationFailed = true;
preparationError = "Interrupted while waiting for Android audio preparation";
reportFailure = true;
break;
}
}
if(preparationFailed) failure = preparationError;
}
if(failure != null)
{
if(reportFailure)
{
AudioBridge.command(AudioBridge.STOP, id);
notifyListeners(PlayerListener.ERROR, failure);
}
return false;
}
return prepared;
}

public void stop()
{
	synchronized(PlatformPlayer.this)
	{
		if(closed || deallocated || (state != Player.STARTED && !running && !startRequested)) return;
		if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
		mediaPosition = getMediaTime();
		running = false;
		startRequested = false;
		positionTimestamp = 0L;
		state = Player.PREFETCHED;
		stopRequested = true;
		final long stoppedAt = mediaPosition;
		final PlayerListener[] stoppedListeners = listenerSnapshot();
		AudioBridge.dispatchPlayerCallback(id, this, () -> {
			if (AudioBridge.isCurrentSharedFilePlayer(id))
				notifyListeners(stoppedListeners, PlayerListener.STOPPED, Long.valueOf(stoppedAt));
			else
				System.out.println("[audio-lifecycle] suppress player=" + id
						+ " event=stopped owner=" + AudioBridge.activeSharedFilePlayerId());
		});
	}
	AudioBridge.command(AudioBridge.STOP, id);
}

public void deallocate()
{
if(closed || deallocated) return;
if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
running = false;
startRequested = false;
mediaPosition = 0L;
positionTimestamp = 0L;
pendingSeekPosition = -1L;
deallocated = true;
synchronized(preparationLock)
{
prepared = false;
preparationFailed = false;
preparationError = null;
preparationLock.notifyAll();
}
AudioBridge.command(AudioBridge.RELEASE, id);
}

public void close()
{
if(closed) return;
closed = true;
deallocated = true;
pendingSeekPosition = -1L;
if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
running = false;
signalPreparationWaiters();
AudioBridge.command(AudioBridge.RELEASE, id);
AudioBridge.forget(id);
}

private void signalPreparationWaiters()
{
synchronized(preparationLock) { preparationLock.notifyAll(); }
}

public void updateVolume(int level, boolean isMuted)
{
volumeLevel = Math.max(0, Math.min(100, level));
muted = isMuted;
if(!deallocated && !closed) AudioBridge.volume(id, volumeLevel, muted);
}

public void setLoopCount(int count)
{
loopCount = count;
if(!deallocated && !closed) AudioBridge.loop(id, count);
}

public long setMediaTime(long now)
{
long requestedPosition = Math.max(0L, now);
synchronized(PlatformPlayer.this)
{
mediaPosition = requestedPosition;
positionTimestamp = running ? System.nanoTime() : 0L;
pendingSeekPosition = !deallocated && !closed ? requestedPosition : -1L;
}
if(!deallocated && !closed) AudioBridge.seek(id, requestedPosition);
return requestedPosition;
}

public long getMediaTime()
{
if(!running || positionTimestamp == 0L) return mediaPosition;
return mediaPosition + Math.max(0L, (System.nanoTime() - positionTimestamp) / 1000L);
}

public boolean isRunning() { return running || startRequested; }

public void onAudioEvent(int event, long value, String detail)
{
if(event == AudioBridge.VIDEO_SIZE)
{
	VideoControlImpl control = videoControl;
	if(control != null)
		control.setSourceSize((int)(value >>> 32), (int)value);
}
else if(event == AudioBridge.PREPARED)
{
duration = value < 0 ? Player.TIME_UNKNOWN : value;
synchronized(preparationLock)
{
if(!closed && !deallocated && !preparationFailed) prepared = true;
preparationLock.notifyAll();
}
}
else if(event == AudioBridge.STARTED)
{
	boolean notifyStarted = false;
	synchronized(PlatformPlayer.this)
	{
		if(closed || deallocated) return;
		if(state != Player.STARTED) return;
		notifyStarted = !startRequested;
		startRequested = false;
		stopRequested = false;
		long requestedSeek = pendingSeekPosition;
		mediaPosition = requestedSeek >= 0L ? requestedSeek : Math.max(0L, value);
		positionTimestamp = System.nanoTime();
		running = true;
		state = Player.STARTED;
	}
	signalPreparationWaiters();
	if(notifyStarted) notifyListeners(PlayerListener.STARTED, Long.valueOf(mediaPosition));
}
else if(event == AudioBridge.STOPPED || event == AudioBridge.SEEK_COMPLETE)
{
	boolean notifyStopped = false;
	synchronized(PlatformPlayer.this)
	{
		if(closed || deallocated) return;
		if(event == AudioBridge.STOPPED)
		{
			pendingSeekPosition = -1L;
			if(stopRequested)
			{
				stopRequested = false;
				if(state != Player.STARTED)
				{
					mediaPosition = Math.max(0L, value);
					positionTimestamp = 0L;
					running = false;
				}
			}
			else if(state == Player.STARTED && (running || startRequested))
			{
				mediaPosition = Math.max(0L, value);
				positionTimestamp = 0L;
				running = false;
				startRequested = false;
				state = Player.PREFETCHED;
				if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
				notifyStopped = true;
			}
			else if(!running)
			{
				mediaPosition = Math.max(0L, value);
				positionTimestamp = 0L;
			}
		}
		else
		{
			mediaPosition = Math.max(0L, value);
			positionTimestamp = running ? System.nanoTime() : 0L;
			pendingSeekPosition = -1L;
		}
	}
			if(event == AudioBridge.STOPPED)
			{
				if(notifyStopped)
				{
					if(AudioBridge.isCurrentSharedFilePlayer(id))
						notifyListeners(PlayerListener.STOPPED, Long.valueOf(mediaPosition));
					else
						System.out.println("[audio-lifecycle] suppress player=" + id
								+ " event=stopped owner=" + AudioBridge.activeSharedFilePlayerId());
				}
			}
}
else if(event == AudioBridge.COMPLETED)
{
	synchronized(PlatformPlayer.this)
	{
		if(closed || deallocated || state != Player.STARTED) return;
		mediaPosition = Math.max(0L, value);
		positionTimestamp = 0L;
		pendingSeekPosition = -1L;
		running = false;
		startRequested = false;
		stopRequested = false;
		completed = true;
		if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
		state = Player.PREFETCHED;
	}
	if(AudioBridge.isCurrentSharedFilePlayer(id))
		notifyListeners(PlayerListener.END_OF_MEDIA, Long.valueOf(mediaPosition));
	else
		System.out.println("[audio-lifecycle] suppress player=" + id
				+ " event=endOfMedia owner=" + AudioBridge.activeSharedFilePlayerId());
}
else if(event == AudioBridge.ERROR)
{
	synchronized(PlatformPlayer.this)
	{
		if(closed || deallocated) return;
		running = false;
		startRequested = false;
		stopRequested = false;
		pendingSeekPosition = -1L;
		if(activeRemoteVolumePlayer == PlatformPlayer.this) activeRemoteVolumePlayer = null;
		positionTimestamp = 0L;
		state = Player.PREFETCHED;
	}
	synchronized(preparationLock)
	{
		preparationFailed = true;
		preparationError = detail;
		preparationLock.notifyAll();
	}
	notifyListeners(PlayerListener.ERROR, detail);
}
}

public void onAudioPreparationFailed(String detail)
{
if(detail == null) detail = "";
synchronized(preparationLock)
{
if(!closed && !deallocated)
{
preparationFailed = true;
preparationError = detail;
}
preparationLock.notifyAll();
}
}
}

	private byte[] toneSequence;

	private class toneControl implements javax.microedition.media.control.ToneControl,
			javax.microedition.media.ToneControl
	{
		public void setSequence(byte[] sequence)
		{
			if(sequence == null || sequence.length == 0)
				throw new IllegalArgumentException("Tone sequence must not be empty");
			toneSequence = sequence.clone();
			if(player instanceof remotePlayer && ((remotePlayer)player).isRunning())
				AudioBridge.toneSequence(((remotePlayer)player).id, toneSequence);
		}
	}

	private class midiPlayer extends audioplayer
	{
		private Sequencer midi;

		private int loops = 0;

		private long tick = 0L;

		public midiPlayer(InputStream stream)
		{
			try
			{
				midi = MidiSystem.getSequencer();
				midi.open();
				midi.setSequence(stream);
				state = Player.PREFETCHED;
			}
			catch (Exception e) 
			{ 
				System.out.println("Couldn't load MIDI file: " + e.getMessage());
				midi.close();
			}
		}

		public void start()
		{
			if(isRunning()) { return; }

			if(midi.getTickPosition() >= midi.getTickLength())
			{
				midi.setTickPosition(0);
			}
			tick = midi.getTickPosition();
			midi.start();
			state = Player.STARTED;
			notifyListeners(PlayerListener.STARTED, tick);
		}

		public void stop()
		{
			if(!isRunning()) { return; }
			midi.stop();
			state = Player.PREFETCHED;
			tick = midi.getTickPosition();
			notifyListeners(PlayerListener.STOPPED, tick);
		}
		public void deallocate()
		{
			midi.close();
		}

		public void setLoopCount(int count)
		{
			loops = count;
			midi.setLoopCount(count);
		}
		public long setMediaTime(long now)
		{
			try
			{
				midi.setTickPosition(now);
			}
			catch (Exception e) { }
			return now;
		}
		public long getMediaTime()
		{
			return midi.getTickPosition();
		}
		public boolean isRunning()
		{
			return midi.isRunning();
		}
	}

	private class wavPlayer extends audioplayer
	{
		/* PCM WAV variables */
		private AudioInputStream wavStream;
		private Clip wavClip;
		/* IMA ADPCM WAV variables */
		private WavImaAdpcmDecoder adpcmDec = new WavImaAdpcmDecoder();
		InputStream decodedStream;
		private int[] wavHeaderData = new int[4];
		
		/* Player control variables */
		private int loops = 0;

		private long time = 0L;

		public wavPlayer(InputStream stream)
		{
			try
			{
				/*
				 * A wav header is generally 44-bytes long, and it is what we need to read in order to get
				 * the stream's format, frame size, bit rate, number of channels, etc. which gives us information
				 * on the kind of codec needed to play or decode the incoming stream. The stream needs to be reset
				 * or else PCM files will be loaded without a header and it might cause issues with playback.
				 */
				stream.mark(48);
				wavHeaderData = adpcmDec.readHeader(stream);
				stream.reset();

				/* We only check for IMA ADPCM at the moment. */
				if(wavHeaderData[0] != 17) /* If it's not IMA ADPCM we don't need to do anything to the stream. */
				{
					wavStream = AudioSystem.getAudioInputStream(stream);
					wavClip = AudioSystem.getClip();
					wavClip.open(wavStream);
					state = Player.PREFETCHED;
				}
				else /* But if it is IMA ADPCM, we have to decode it manually. */
				{
					decodedStream = adpcmDec.decodeImaAdpcm(stream, wavHeaderData);
					wavStream = AudioSystem.getAudioInputStream(decodedStream);
					wavClip = AudioSystem.getClip();
					wavClip.open(wavStream);
					state = Player.PREFETCHED;
				}
			}
			catch (Exception e) 
			{ 
				System.out.println("Couldn't load wav file: " + e.getMessage());
				wavClip.close();
			}
		}

		public void start()
		{
			if(isRunning()) { return; }
			
			if(wavClip.getFramePosition() >= wavClip.getFrameLength())
			{
				wavClip.setFramePosition(0);
			}
			time = wavClip.getMicrosecondPosition();
			wavClip.start();
			state = Player.STARTED;
			notifyListeners(PlayerListener.STARTED, time);
		}

		public void stop()
		{
			if(!isRunning()) { return; }
			wavClip.stop();
			time = wavClip.getMicrosecondPosition();
			state = Player.PREFETCHED;
			notifyListeners(PlayerListener.STOPPED, time);
		}

		public void setLoopCount(int count)
		{
			loops = count;
			wavClip.loop(count);
		}

		public long setMediaTime(long now)
		{
			wavClip.setMicrosecondPosition(now);
			return now;
		}
		public long getMediaTime()
		{
			return wavClip.getMicrosecondPosition();
		}

		public boolean isRunning()
		{
			return wavClip.isRunning();
		}
	}

	// Controls //

	private class midiControl implements javax.microedition.media.control.MIDIControl
	{
		public int[] getBankList(boolean custom) { return new int[]{}; }

		public int getChannelVolume(int channel) { return 0; }

		public java.lang.String getKeyName(int bank, int prog, int key) { return ""; }

		public int[] getProgram(int channel) { return new int[]{}; }

		public int[] getProgramList(int bank) { return new int[]{}; }

		public java.lang.String getProgramName(int bank, int prog) { return ""; }

		public boolean isBankQuerySupported() { return false; }

		public int longMidiEvent(byte[] data, int offset, int length) { return 0; }

public void setChannelVolume(int channel, int volume)
{
if(player instanceof remotePlayer)
{
AudioBridge.midiChannelVolume(((remotePlayer)player).id, channel, volume);
}
}

		public void setProgram(int channel, int bank, int program)
		{
			if(player instanceof remotePlayer)
			{
				int midiChannel = channel & 15;
				int bankValue = Math.max(0, Math.min(16383, bank));
				AudioBridge.midiEvent(((remotePlayer)player).id,
					0xb0 | midiChannel, 0, (bankValue >> 7) & 127);
				AudioBridge.midiEvent(((remotePlayer)player).id,
					0xb0 | midiChannel, 32, bankValue & 127);
				AudioBridge.midiEvent(((remotePlayer)player).id,
					0xc0 | midiChannel, Math.max(0, Math.min(127, program)), 0);
			}
		}

public void shortMidiEvent(int type, int data1, int data2)
{
if(player instanceof remotePlayer)
{
AudioBridge.midiEvent(((remotePlayer)player).id, type, data1, data2);
}
}
	}

	private class volumeControl implements javax.microedition.media.control.VolumeControl
	{
		private int level = 100;
		private boolean muted = false;

		public int getLevel() { return level; }

		public boolean isMuted() { return muted; }

public int setLevel(int value)
{
level = Math.max(0, Math.min(100, value));
updateVolume(level, muted);
return level;
}

public void setMute(boolean mute)
{
muted = mute;
updateVolume(level, muted);
}
	}

	private class tempoControl implements javax.microedition.media.control.TempoControl
	{
		int tempo = 5000;
		int rate = 5000;

		public int getTempo() { return tempo; }

		public int setTempo(int millitempo) { tempo = millitempo; return tempo; }

		// RateControl interface
		public int getMaxRate() { return rate; }

		public int getMinRate() { return rate; }

		public int getRate() { return rate; }

		public int setRate(int millirate) { rate=millirate; return rate; }
	}
}
