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

import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.lcdui.game.Sprite;

import com.nokia.mid.ui.DirectGraphics;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.SinglePixelPackedSampleModel;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class PlatformGraphics extends javax.microedition.lcdui.Graphics implements DirectGraphics
{
	protected BufferedImage canvas;
	protected Graphics2D gc;

	protected Color awtColor;
private int[] androidTextPixels = new int[0];
private BufferedImage androidTextBitmap;
private Map<AndroidTextRasterKey, BufferedImage> androidTextRasterCache;
private long androidTextRasterCacheBytes;
private static final int MAX_ANDROID_TEXT_RASTER_CACHE_ENTRIES = 24;
private static final long MAX_ANDROID_TEXT_RASTER_CACHE_BYTES = 2L * 1024L * 1024L;
private int[] copyAreaPixels = new int[0];
private int[] rgbBlitPixels = new int[0];
private BufferedImage rgbBlitBitmap;

	protected int strokeStyle = SOLID;

	private boolean skipRasterDrawing()
	{
		return platformImage != null && platformImage.isRenderingSurface()
				&& !MobilePlatform.isRenderingEnabled();
	}

	public PlatformGraphics platformGraphics;
	public PlatformImage platformImage;

	public PlatformGraphics(PlatformImage image)
	{
		canvas = image.getCanvas();
		gc = canvas.createGraphics();
		platformImage = image;

		platformGraphics = this;

		clipX = 0;
		clipY = 0;
clipWidth = image.getWidth();
clipHeight = image.getHeight();
if (image.getPixelScale() > 1)
gc.scale(image.getPixelScale(), image.getPixelScale());

		setColor(0,0,0);
		gc.setBackground(new Color(0, 0, 0, 0));
		gc.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		gc.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
				RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		gc.setFont(font.platformFont.awtFont);
	}

	public void reset() //Internal use method, resets the Graphics object to its inital values
	{
		translate(-1 * translateX, -1 * translateY);
setClip(0, 0, platformImage.getWidth(), platformImage.getHeight());
		setColor(0,0,0);
		setFont(Font.getDefaultFont());
		setStrokeStyle(SOLID);
	}

	public Graphics2D getGraphics2D()
	{
		return gc;
	}

	public BufferedImage getCanvas()
	{
		return canvas;
	}

public int getPixelScale()
{
return platformImage == null ? 1 : platformImage.getPixelScale();
}

private void drawPlatformImage(PlatformImage source, int sourceX, int sourceY,
int sourceWidth, int sourceHeight, int destinationX, int destinationY,
int destinationWidth, int destinationHeight)
{
if (BitmapUpscaling.draw(gc, source, sourceX, sourceY, sourceWidth, sourceHeight,
destinationX, destinationY, destinationWidth, destinationHeight,
getPixelScale(), Sprite.TRANS_NONE)) return;
drawPlatformImageRaw(source, sourceX, sourceY, sourceWidth, sourceHeight,
destinationX, destinationY, destinationWidth, destinationHeight);
}

private void drawPlatformImageRaw(PlatformImage source, int sourceX, int sourceY,
int sourceWidth, int sourceHeight, int destinationX, int destinationY,
int destinationWidth, int destinationHeight)
{
int scale = source.getPixelScale();
gc.drawImage(source.getCanvas(),
destinationX, destinationY,
destinationX + destinationWidth, destinationY + destinationHeight,
sourceX * scale, sourceY * scale,
(sourceX + sourceWidth) * scale, (sourceY + sourceHeight) * scale, null);
}

	public void clearRect(int x, int y, int width, int height)
	{
		if (skipRasterDrawing()) return;
		gc.clearRect(x, y, width, height);
	}

	public void copyArea(int subx, int suby, int subw, int subh, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
if (subw <= 0 || subh <= 0) return;
if (getPixelScale() > 1) {
int scale = getPixelScale();
int destX = AnchorX(x, subw, anchor) + translateX;
int destY = AnchorY(y, subh, anchor) + translateY;
int sourceWidth = subw * scale, sourceHeight = subh * scale;
int pixelCount = sourceWidth * sourceHeight;
if (copyAreaPixels.length < pixelCount) copyAreaPixels = new int[pixelCount];
canvas.getRGB(subx * scale, suby * scale, sourceWidth, sourceHeight,
	copyAreaPixels, 0, sourceWidth);
int physicalLeft = Math.max(Math.max(destX, clipX + translateX), 0) * scale;
int physicalTop = Math.max(Math.max(destY, clipY + translateY), 0) * scale;
int physicalRight = Math.min(Math.min(destX + subw,
clipX + translateX + clipWidth), platformImage.getWidth()) * scale;
int physicalBottom = Math.min(Math.min(destY + subh,
clipY + translateY + clipHeight), platformImage.getHeight()) * scale;
if (physicalRight <= physicalLeft || physicalBottom <= physicalTop) return;
DataBufferInt buffer = (DataBufferInt)canvas.getRaster().getDataBuffer();
SinglePixelPackedSampleModel sample =
(SinglePixelPackedSampleModel)canvas.getRaster().getSampleModel();
int[] destination = buffer.getData();
int destinationStart = buffer.getOffset()
+ sample.getOffset(physicalLeft, physicalTop);
int sourceStart = (physicalTop - destY * scale) * sourceWidth
+ physicalLeft - destX * scale;
int stride = sample.getScanlineStride();
for (int row = 0; row < physicalBottom - physicalTop; row++) {
int src = sourceStart + row * sourceWidth;
int dst = destinationStart + row * stride;
for (int col = 0; col < physicalRight - physicalLeft; col++)
destination[dst + col] = copyAreaPixels[src + col] | 0xff000000;
}
return;
}
// Snapshot before writing: a camera scroll often copies overlapping areas of
// this same canvas. A getSubimage() view aliases the destination, so drawing it
// back can smear one source pixel across the whole region.
int pixelCount = subw * subh;
if (copyAreaPixels.length < pixelCount) copyAreaPixels = new int[pixelCount];
canvas.getRGB(subx, suby, subw, subh, copyAreaPixels, 0, subw);

int destX = AnchorX(x, subw, anchor) + translateX;
int destY = AnchorY(y, subh, anchor) + translateY;
int left = Math.max(Math.max(destX, clipX + translateX), 0);
int top = Math.max(Math.max(destY, clipY + translateY), 0);
int right = Math.min(Math.min(destX + subw, clipX + translateX + clipWidth), canvas.getWidth());
int bottom = Math.min(Math.min(destY + subh, clipY + translateY + clipHeight), canvas.getHeight());
if (right <= left || bottom <= top) return;

if (canvas.getType() == BufferedImage.TYPE_INT_ARGB
		|| canvas.getType() == BufferedImage.TYPE_INT_RGB)
{
	DataBufferInt buffer = (DataBufferInt)canvas.getRaster().getDataBuffer();
	SinglePixelPackedSampleModel sample =
			(SinglePixelPackedSampleModel)canvas.getRaster().getSampleModel();
	int[] destination = buffer.getData();
	int destinationStart = buffer.getOffset() + sample.getOffset(left, top);
	int stride = sample.getScanlineStride();
	int sourceStart = (top - destY) * subw + (left - destX);
	for (int row = 0; row < bottom - top; row++)
	{
		int source = sourceStart + row * subw;
		int dest = destinationStart + row * stride;
		for (int col = 0; col < right - left; col++)
		{
			// J2ME Loader copies this region as an opaque bitmap, not as
			// SrcOver artwork; preserve that behavior for framebuffer scrolls.
destination[dest + col] = copyAreaPixels[source + col] | 0xff000000;
		}
	}
}
else
{
	for (int row = top; row < bottom; row++)
	{
		for (int col = left; col < right; col++)
		{
			int source = (row - destY) * subw + (col - destX);
			canvas.setRGB(col, row, copyAreaPixels[source] | 0xff000000);
		}
	}
}
	}

	public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle)
	{
		if (skipRasterDrawing()) return;
		gc.drawArc(x, y, width, height, startAngle, arcAngle);
	}

	public void drawChar(char character, int x, int y, int anchor)
	{
		drawString(Character.toString(character), x, y, anchor);
	}

	public void drawChars(char[] data, int offset, int length, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
		char[] str = new char[length];
		for(int i=offset; i<offset+length; i++)
		{
			if(i>=0 && i<data.length)
			{
				str[i-offset] = data[i];
			}
		}	
		drawString(new String(str), x, y, anchor);
	}

	public void drawImage(Image image, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
		try
		{
			int imgWidth = image.getWidth();
			int imgHeight = image.getHeight();

			x = AnchorX(x, imgWidth, anchor);
			y = AnchorY(y, imgHeight, anchor);

drawPlatformImage(image.platformImage, 0, 0, imgWidth, imgHeight,
x, y, imgWidth, imgHeight);
		}
		catch (Exception e)
		{
			System.out.println("drawImage A:"+e.getMessage());
		}
	}

	public void drawImage(Image image, int x, int y)
	{
		if (skipRasterDrawing()) return;
		try
		{
drawPlatformImage(image.platformImage, 0, 0,
image.getWidth(), image.getHeight(), x, y, image.getWidth(), image.getHeight());
		}
		catch (Exception e)
		{
			System.out.println("drawImage B:"+e.getMessage());
		}
	}

	public void drawImage2(Image image, int x, int y) // Internal use method called by PlatformImage
	{
		if (skipRasterDrawing()) return;
drawPlatformImage(image.platformImage, 0, 0,
image.getWidth(), image.getHeight(), x, y, image.getWidth(), image.getHeight());
}

public void drawImage2(PlatformImage image, int x, int y)
{
if (skipRasterDrawing()) return;
drawPlatformImage(image, 0, 0,
image.getWidth(), image.getHeight(), x, y, image.getWidth(), image.getHeight());
	}
	public void drawImage2(BufferedImage image, int x, int y) // Internal use method called by PlatformImage
	{
		if (skipRasterDrawing()) return;
		gc.drawImage(image, x, y, null);
	}
	public void drawImage2Test(BufferedImage image, int x, int y)
	{
		if (skipRasterDrawing()) return;
		// This Fixes some transparency issues with some images drawn 
		// with Nokia drawImage in a few games.  
		// There's probably a deeper underlying issue.
		int row=0;
		int col=0; 
		int imgWidth = image.getWidth();
		int imgHeight = image.getHeight();
		int cwidth = canvas.getWidth();
		int cheight = canvas.getHeight();
		int width = imgWidth;
		int height = imgHeight;

		try
		{
			int[] datargb = image.getRGB(0,0, imgWidth,imgHeight, null,0,imgWidth);
			if(x+width>=cwidth+1) { width -= ((x+width)-cwidth); }
			if(y+height>=cheight+1) { height-=((y+height)-cheight); }
			for(row=0; row<height; row++)
			{
				for(col=0; col<width; col++)
				{
					int c = datargb[col+ row*imgWidth] & 0xFFFFFFFF;
					if(c!=0xFF000000)
					{
						canvas.setRGB(col+x, row+y, c);
					}
				}
			}
		}
		catch (Exception e)
		{
			System.out.println("drawImage C:"+e.getMessage());
		}
	}

	public void flushGraphics(Image image, int x, int y, int width, int height)
	{
		if (skipRasterDrawing()) return;
if (image == null || image.platformImage == null
|| x < 0 || y < 0 || width <= 0 || height <= 0
|| (long)x + width > image.getWidth()
|| (long)y + height > image.getHeight()) return;
drawPlatformImage(image.platformImage, x, y, width, height,
x, y, width, height);
	}

	public void drawRegion(Image image, int subx, int suby, int subw, int subh, int transform, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
		try
		{
			if(transform == 0)
			{
				if (subx < 0 || suby < 0 || subw < 1 || subh < 1
|| (long) subx + subw > image.getWidth()
|| (long) suby + subh > image.getHeight()) return;
				x = AnchorX(x, subw, anchor);
				y = AnchorY(y, subh, anchor);
drawPlatformImage(image.platformImage, subx, suby, subw, subh,
x, y, subw, subh);
			}
			else
			{
				boolean swapsAxes = transform == Sprite.TRANS_ROT90
						|| transform == Sprite.TRANS_ROT270
						|| transform == Sprite.TRANS_MIRROR_ROT90
						|| transform == Sprite.TRANS_MIRROR_ROT270;
				int destinationWidth = swapsAxes ? subh : subw;
				int destinationHeight = swapsAxes ? subw : subh;
				x = AnchorX(x, destinationWidth, anchor);
				y = AnchorY(y, destinationHeight, anchor);
				if (BitmapUpscaling.draw(gc, image.platformImage, subx, suby, subw, subh,
						x, y, destinationWidth, destinationHeight, getPixelScale(), transform)) {
					return;
				}
				PlatformImage sub = new PlatformImage(image, subx, suby, subw, subh, transform);
				drawPlatformImageRaw(sub, 0, 0, sub.width, sub.height,
						x, y, sub.width, sub.height);
			}
		}
		catch (Exception e)
		{
			//System.out.println("drawRegion A (x:"+x+" y:"+y+" w:"+subw+" h:"+subh+"):"+e.getMessage());
		}
	}

	public void drawRGB(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height, boolean processAlpha)
	{
		if (width < 1 || height < 1) return;
		if (rgbData == null) throw new NullPointerException("rgbData");
		long first=offset, last=first+(long)(height-1)*scanlength;
		if(Math.min(first,last)<0 || Math.max(first,last)+width>rgbData.length)
			throw new ArrayIndexOutOfBoundsException("RGB source outside array");
		if (skipRasterDrawing()) return;
if (getPixelScale() > 1) {
if (rgbBlitBitmap == null || rgbBlitBitmap.getWidth() < width
|| rgbBlitBitmap.getHeight() < height) {
int bitmapWidth = Math.max(width,
rgbBlitBitmap == null ? 0 : rgbBlitBitmap.getWidth());
int bitmapHeight = Math.max(height,
rgbBlitBitmap == null ? 0 : rgbBlitBitmap.getHeight());
rgbBlitBitmap = new BufferedImage(bitmapWidth, bitmapHeight,
BufferedImage.TYPE_INT_ARGB);
}
if (processAlpha) rgbBlitBitmap.setRGB(0, 0, width, height,
rgbData, offset, scanlength);
else {
int pixelCount = width * height;
if (rgbBlitPixels.length < pixelCount)
rgbBlitPixels = new int[pixelCount];
for (int row = 0; row < height; row++)
for (int col = 0; col < width; col++)
rgbBlitPixels[row * width + col] =
rgbData[offset + row * scanlength + col] | 0xff000000;
rgbBlitBitmap.setRGB(0, 0, width, height, rgbBlitPixels, 0, width);
}
gc.drawImage(rgbBlitBitmap, x, y, x + width, y + height,
0, 0, width, height, null);
return;
}
		if(canvas.getType()==BufferedImage.TYPE_INT_ARGB||canvas.getType()==BufferedImage.TYPE_INT_RGB) {
			int dx=x+translateX, dy=y+translateY;
			int left=Math.max(Math.max(dx,clipX+translateX),0);
			int top=Math.max(Math.max(dy,clipY+translateY),0);
			int right=Math.min(Math.min(dx+width,clipX+translateX+clipWidth),canvas.getWidth());
			int bottom=Math.min(Math.min(dy+height,clipY+translateY+clipHeight),canvas.getHeight());
			if(right<=left||bottom<=top) return;
			DataBufferInt buffer=(DataBufferInt)canvas.getRaster().getDataBuffer();
			SinglePixelPackedSampleModel sample=(SinglePixelPackedSampleModel)canvas.getRaster().getSampleModel();
			int[] destination=buffer.getData();
			int destinationStart=buffer.getOffset()+sample.getOffset(left,top);
			int sourceStart=offset+(top-dy)*scanlength+(left-dx);
			int stride=sample.getScanlineStride();
			for(int row=0;row<bottom-top;row++) {
				int source=sourceStart+row*scanlength,dest=destinationStart+row*stride;
				for(int col=0;col<right-left;col++) {
					int pixel=rgbData[source+col];
					destination[dest+col]=processAlpha?over(pixel,destination[dest+col]):pixel|0xff000000;
				}
			}
			return;
		}
		BufferedImage temp=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
		if(processAlpha) temp.setRGB(0,0,width,height,rgbData,offset,scanlength);
		else {
			int[] opaque=new int[width*height];
			for(int row=0;row<height;row++) for(int col=0;col<width;col++)
				opaque[row*width+col]=rgbData[offset+row*scanlength+col]|0xff000000;
			temp.setRGB(0,0,width,height,opaque,0,width);
		}
		gc.drawImage(temp,x,y,null);
	}

/** Blits an already high-density render target without scaling it a second time. */
public void drawRGBPhysical(int[] rgbData, int offset, int scanlength,
int x, int y, int width, int height, boolean processAlpha)
{
if (rgbData == null) throw new NullPointerException("rgbData");
if (width < 1 || height < 1) return;
long first = offset, last = first + (long)(height - 1) * scanlength;
if (Math.min(first, last) < 0 || Math.max(first, last) + width > rgbData.length)
throw new ArrayIndexOutOfBoundsException("RGB source outside array");
if (skipRasterDrawing()) return;
int scale = getPixelScale();
int left = Math.max(Math.max((x + translateX) * scale,
		(clipX + translateX) * scale), 0);
int top = Math.max(Math.max((y + translateY) * scale,
		(clipY + translateY) * scale), 0);
int right = Math.min(Math.min((x + translateX) * scale + width,
		(clipX + translateX + clipWidth) * scale), canvas.getWidth());
int bottom = Math.min(Math.min((y + translateY) * scale + height,
		(clipY + translateY + clipHeight) * scale), canvas.getHeight());
if (right <= left || bottom <= top) return;
DataBufferInt buffer = (DataBufferInt)canvas.getRaster().getDataBuffer();
SinglePixelPackedSampleModel sample =
		(SinglePixelPackedSampleModel)canvas.getRaster().getSampleModel();
int[] destination = buffer.getData();
int destinationStart = buffer.getOffset() + sample.getOffset(left, top);
int sourceStart = offset + (top - (y + translateY) * scale) * scanlength
		+ left - (x + translateX) * scale;
int stride = sample.getScanlineStride();
for (int row = 0; row < bottom - top; row++) {
	int source = sourceStart + row * scanlength;
	int dest = destinationStart + row * stride;
	for (int col = 0; col < right - left; col++) {
		int pixel = rgbData[source + col];
		destination[dest + col] = processAlpha
				? over(pixel, destination[dest + col]) : pixel | 0xff000000;
	}
}
}

	private static int over(int src,int dst)
	{
		int sa=src>>>24;
		if(sa==255) return src;
		if(sa==0) return dst;
		int da=dst>>>24, inv=255-sa, oa=sa+(da*inv+127)/255;
		return (oa<<24)|(overChannel((src>>>16)&255,(dst>>>16)&255,sa,da,inv,oa)<<16)
				|(overChannel((src>>>8)&255,(dst>>>8)&255,sa,da,inv,oa)<<8)
				|overChannel(src&255,dst&255,sa,da,inv,oa);
	}

	private static int overChannel(int s,int d,int sa,int da,int inv,int oa)
	{
		return oa==0?0:(s*sa*255+d*da*inv+oa*127)/(oa*255);
	}


	public void drawLine(int x1, int y1, int x2, int y2)
	{
		if (skipRasterDrawing()) return;
		gc.drawLine(x1, y1, x2, y2);
	}

	public void drawRect(int x, int y, int width, int height)
	{
		if (skipRasterDrawing()) return;
		gc.drawRect(x, y, width, height);
	}

	public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight)
	{
		if (skipRasterDrawing()) return;
		gc.drawRoundRect(x, y, width, height, arcWidth, arcHeight);
	}

	public void drawString(String str, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
if(str!=null && str.length()>0)
		{
if(font.platformFont.hasAndroidFontBridge())
{
drawStringWithAndroidCanvas(str, x, y, anchor);
return;
}
			gc.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
					RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			if (font.platformFont.isMonospaceFace()) {
				gc.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
						RenderingHints.VALUE_FRACTIONALMETRICS_DEFAULT);
				java.awt.FontMetrics metrics = gc.getFontMetrics(font.platformFont.awtFont);
				int drawX = AnchorX(x, metrics.stringWidth(str), anchor);
				int baseline = stringBaseline(y, metrics.getAscent(),
						metrics.getHeight(), anchor);
				font.platformFont.drawString(gc, str, drawX, baseline);
				return;
			}
			gc.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
					RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			java.awt.FontMetrics metrics = gc.getFontMetrics(font.platformFont.awtFont);
			TextLayout layout = font.platformFont.textLayout(gc, str);
			float drawX = AnchorX((float)x, layout.getAdvance(), anchor);
			y = androidStringBaseline(y, metrics.getAscent(), metrics.getHeight(),
					font.platformFont.getAscentOffset(), anchor);
			layout.draw(gc, drawX, y);
		}
	}

private void drawStringWithAndroidCanvas(String str, int x, int y, int anchor)
{
int pixelScale = getPixelScale();
AndroidFontBridge.RenderedText text =
font.platformFont.renderAndroidText(str, pixelScale);
if(text == null || text.width == 0 || text.height == 0) return;
int color = awtColor.getRGB();
BufferedImage textBitmap;
if (platformImage.isRenderingSurface()) {
textBitmap = getCachedAndroidTextRaster(text, color);
if (textBitmap == null) {
textBitmap = createAndroidTextRaster(text, color);
cacheAndroidTextRaster(text, color, textBitmap);
}
} else {
int colorAlpha = (color >>> 24) & 0xff;
int colorRgb = color & 0x00ffffff;
int pixelCount = text.width * text.height;
if (androidTextPixels.length < pixelCount)
androidTextPixels = new int[pixelCount];
for(int i = 0; i < pixelCount; i++)
{
int alpha = (text.mask[i] & 0xff) * colorAlpha / 255;
androidTextPixels[i] = (alpha << 24) | colorRgb;
}
if (androidTextBitmap == null || androidTextBitmap.getWidth() < text.width
|| androidTextBitmap.getHeight() < text.height) {
int bitmapWidth = Math.max(text.width,
androidTextBitmap == null ? 0 : androidTextBitmap.getWidth());
int bitmapHeight = Math.max(text.height,
androidTextBitmap == null ? 0 : androidTextBitmap.getHeight());
androidTextBitmap = new BufferedImage(bitmapWidth, bitmapHeight,
BufferedImage.TYPE_INT_ARGB);
}
androidTextBitmap.setRGB(0, 0, text.width, text.height,
androidTextPixels, 0, text.width);
textBitmap = androidTextBitmap.getSubimage(0, 0, text.width, text.height);
}
float drawX = AnchorX((float)x, text.advance / pixelScale, anchor);
boolean preserveSystemFontBaseline = font.platformFont.usesAndroidSystemFontBackend();
int baseline = androidStringBaseline(y,
		Math.round(text.metrics.ascent / (float)pixelScale),
		Math.round(text.metrics.height() / (float)pixelScale),
		Math.round(text.metrics.ascentOffset / (float)pixelScale), anchor,
		preserveSystemFontBaseline);
AffineTransform transform = new AffineTransform();
transform.translate((double)drawX + text.left / (double)pixelScale,
		(double)baseline + text.top / (double)pixelScale);
transform.scale(1.0 / pixelScale, 1.0 / pixelScale);
gc.drawImage(textBitmap, transform, null);
}

private BufferedImage getCachedAndroidTextRaster(
		AndroidFontBridge.RenderedText text, int color)
{
if (androidTextRasterCache == null) return null;
return androidTextRasterCache.get(new AndroidTextRasterKey(text, color));
}

private BufferedImage createAndroidTextRaster(
		AndroidFontBridge.RenderedText text, int color)
{
BufferedImage image = new BufferedImage(text.width, text.height,
		BufferedImage.TYPE_INT_ARGB);
int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
int colorAlpha = (color >>> 24) & 0xff;
int colorRgb = color & 0x00ffffff;
for (int index = 0; index < pixels.length; index++) {
int alpha = (text.mask[index] & 0xff) * colorAlpha / 255;
pixels[index] = (alpha << 24) | colorRgb;
}
return image;
}

private void cacheAndroidTextRaster(AndroidFontBridge.RenderedText text,
		int color, BufferedImage image)
{
long bytes = (long)image.getWidth() * image.getHeight() * 4L;
if (bytes > MAX_ANDROID_TEXT_RASTER_CACHE_BYTES) return;
if (androidTextRasterCache == null) {
androidTextRasterCache = new LinkedHashMap<AndroidTextRasterKey, BufferedImage>(
		32, 0.75f, true);
}
AndroidTextRasterKey key = new AndroidTextRasterKey(text, color);
BufferedImage previous = androidTextRasterCache.remove(key);
if (previous != null)
androidTextRasterCacheBytes -= (long)previous.getWidth() * previous.getHeight() * 4L;
Iterator<Map.Entry<AndroidTextRasterKey, BufferedImage>> entries =
		androidTextRasterCache.entrySet().iterator();
while ((androidTextRasterCacheBytes + bytes > MAX_ANDROID_TEXT_RASTER_CACHE_BYTES
		|| androidTextRasterCache.size() >= MAX_ANDROID_TEXT_RASTER_CACHE_ENTRIES)
		&& entries.hasNext()) {
BufferedImage oldest = entries.next().getValue();
androidTextRasterCacheBytes -= (long)oldest.getWidth() * oldest.getHeight() * 4L;
entries.remove();
}
androidTextRasterCache.put(key, image);
androidTextRasterCacheBytes += bytes;
}

private static final class AndroidTextRasterKey
{
private final AndroidFontBridge.RenderedText text;
private final int color;

AndroidTextRasterKey(AndroidFontBridge.RenderedText text, int color)
{
this.text = text;
this.color = color;
}

@Override public int hashCode()
{
return System.identityHashCode(text) * 31 + color;
}

@Override public boolean equals(Object other)
{
if (this == other) return true;
if (!(other instanceof AndroidTextRasterKey)) return false;
AndroidTextRasterKey key = (AndroidTextRasterKey)other;
return text == key.text && color == key.color;
}
}

	public void drawSubstring(String str, int offset, int len, int x, int y, int anchor)
	{
		if (skipRasterDrawing()) return;
		if (str.length() >= offset + len)
		{
			drawString(str.substring(offset, offset+len), x, y, anchor);
		}
	}

	public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle)
	{
		if (skipRasterDrawing()) return;
		gc.fillArc(x, y, width, height, startAngle, arcAngle);
	}

	public void fillRect(int x, int y, int width, int height)
	{
		if (skipRasterDrawing()) return;
		gc.fillRect(x, y, width, height);
	}

	public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight)
	{
		if (skipRasterDrawing()) return;
		gc.fillRoundRect(x, y, width, height, arcWidth, arcHeight);
		gc.fillRect(x, y, width, height);
	}

	//public int getBlueComponent() { }
	//public Font getFont() { return font; }
	//public int getColor() { return color; }
	//public int getGrayScale() { }
	//public int getGreenComponent() { }
	//public int getRedComponent() { }
	//public int getStrokeStyle() { return strokeStyle; }

	public void setColor(int rgb)
	{
		setColor((rgb>>16) & 0xFF, (rgb>>8) & 0xFF, rgb & 0xFF);
	}

	public void setColor(int r, int g, int b)
	{
		color = (r<<16) + (g<<8) + b;
		colorAlpha = 0xFF;
		awtColor = new Color(r, g, b);
		gc.setColor(awtColor);
	}

	public void setFont(Font font)
	{
		super.setFont(font);
		gc.setFont(font.platformFont.awtFont);
	}
	//public void setGrayScale(int value)
	//public void setStrokeStyle(int style)

	public void setClip(int x, int y, int width, int height)
	{
		gc.setClip(x, y, width, height);
		clipX = (int)gc.getClipBounds().getX();
		clipY = (int)gc.getClipBounds().getY();
		clipWidth = (int)gc.getClipBounds().getWidth();
		clipHeight = (int)gc.getClipBounds().getHeight();
	}

	public void clipRect(int x, int y, int width, int height)
	{
		gc.clipRect(x, y, width, height);
		clipX = (int)gc.getClipBounds().getX();
		clipY = (int)gc.getClipBounds().getY();
		clipWidth = (int)gc.getClipBounds().getWidth();
		clipHeight = (int)gc.getClipBounds().getHeight();
	}

	//public int getTranslateX() { }
	//public int getTranslateY() { }

	public void translate(int x, int y)
	{
		translateX += x;
		translateY += y;
		gc.translate(x, y);
		clipX -= x;
		clipY -= y;
	}

	private int AnchorX(int x, int width, int anchor)
	{
		int xout = x;
		if((anchor & HCENTER)>0) { xout = x-(width/2); }
		if((anchor & RIGHT)>0) { xout = x-width; }
		if((anchor & LEFT)>0) { xout = x; }
		return xout;
	}

	private float AnchorX(float x, float width, int anchor)
	{
		float xout = x;
		if((anchor & HCENTER)>0) { xout = x-(width/2.0f); }
		if((anchor & RIGHT)>0) { xout = x-width; }
		if((anchor & LEFT)>0) { xout = x; }
		return xout;
	}

static int stringBaseline(int y, int ascent, int height, int anchor)
{
if((anchor & BASELINE) != 0) return y;
return AnchorY(y + ascent - 1, height, anchor);
}

static int androidStringBaseline(int y, int ascent, int height, int ascentOffset, int anchor)
{
return androidStringBaseline(y, ascent, height, ascentOffset, anchor, false);
}

static int androidStringBaseline(int y, int ascent, int height, int ascentOffset,
		int anchor, boolean preserveBaselineAnchor)
{
int baseline = stringBaseline(y, ascent + ascentOffset, height, anchor) - ascentOffset;
if (preserveBaselineAnchor && (anchor & BASELINE) != 0) baseline += ascentOffset;
return baseline;
}

private static int AnchorY(int y, int height, int anchor)
	{
		int yout = y;
		if((anchor & VCENTER)>0) { yout = y-(height/2); }
		if((anchor & TOP)>0) { yout = y; }
		if((anchor & BOTTOM)>0) { yout = y-height; }
		if((anchor & BASELINE)>0) { yout = y+height; }
		return yout;
	}

	public void setAlphaRGB(int ARGB)
	{
		gc.setColor(new Color(ARGB, true));
	}

	/*
		****************************
			Nokia Direct Graphics
		****************************
	*/
	// http://www.j2megame.org/j2meapi/Nokia_UI_API_1_1/com/nokia/mid/ui/DirectGraphics.html

	private int colorAlpha;

	public int getNativePixelFormat() { return DirectGraphics.TYPE_INT_8888_ARGB; }

	public int getAlphaComponent() { return colorAlpha; }

	public void setARGBColor(int argbColor)
	{
		colorAlpha = (argbColor>>>24) & 0xFF;
		color = argbColor & 0x00FFFFFF;
		awtColor = new Color(argbColor, true);
		gc.setColor(awtColor);
	}

	public void drawImage(javax.microedition.lcdui.Image img, int x, int y, int anchor, int manipulation)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("Nokia drawImage");
		BufferedImage image = manipulateImage(img.platformImage.getCanvas(), manipulation);
int scale = img.platformImage.getPixelScale();
int outWidth = image.getWidth() / scale;
int outHeight = image.getHeight() / scale;
x = AnchorX(x, outWidth, anchor);
y = AnchorY(y, outHeight, anchor);
gc.drawImage(image, x, y, x + outWidth, y + outHeight,
0, 0, image.getWidth(), image.getHeight(), null);
		//drawImage2Test(image, x, y);
	}

	public void drawPixels(byte[] pixels, byte[] transparencyMask, int offset, int scanlength, int x, int y, int width, int height, int manipulation, int format)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("drawPixels A "+format); // Found In Use
		int[] Type1 = {0xFFFFFFFF, 0xFF000000, 0x00FFFFFF, 0x00000000};
		int c = 0;
		int[] data;
		BufferedImage temp;
		switch(format)
		{
			case -1: // TYPE_BYTE_1_GRAY_VERTICAL // used by Monkiki's Castles
				data = new int[width*height];
				int ods = offset / scanlength;
				int oms = offset % scanlength;
				int b = ods % 8; //Bit offset in a byte
				for (int yj = 0; yj < height; yj++)
				{
					int ypos = yj * width;
					int tmp = (ods + yj) / 8 * scanlength+oms;
					for (int xj = 0; xj < width; xj++)
					{
						c = ((pixels[tmp + xj]>>b)&1);
						if(transparencyMask!=null) { c |= (((transparencyMask[tmp + xj]>>b)&1)^1)<<1; }
						data[(yj*width)+xj] = Type1[c];
					}
					b++;
					if(b>7) b=0;
				}

				temp = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
				temp.setRGB(0, 0, width, height, data, 0, width);
				gc.drawImage(manipulateImage(temp, manipulation), x, y, null);
			break;

			case 1: // TYPE_BYTE_1_GRAY // used by Monkiki's Castles
				data = new int[pixels.length*8];

				for(int i=(offset/8); i<pixels.length; i++)
				{
					for(int j=7; j>=0; j--)
					{
						c = ((pixels[i]>>j)&1);
						if(transparencyMask!=null) { c |= (((transparencyMask[i]>>j)&1)^1)<<1; }
						data[(i*8)+(7-j)] = Type1[c];
					}
				}
				temp = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
				temp.setRGB(0, 0, width, height, data, 0, scanlength);
				gc.drawImage(manipulateImage(temp, manipulation), x, y, null);
			break;

			default: System.out.println("drawPixels A : Format " + format + " Not Implemented");
		}
	}

	public void drawPixels(int[] pixels, boolean transparency, int offset, int scanlength, int x, int y, int width, int height, int manipulation, int format)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("drawPixels B "+format+" "+transparency); // Found In Use
		BufferedImage temp = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		temp.setRGB(0, 0, width, height, pixels, offset, scanlength);
		BufferedImage temp2 = manipulateImage(temp, manipulation);
		gc.drawImage(temp2, x, y, null);
	}

	public void drawPixels(short[] pixels, boolean transparency, int offset, int scanlength, int x, int y, int width, int height, int manipulation, int format)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("drawPixels C "+format+" "+transparency); // Found In Use
		int[] data = new int[pixels.length];
		for(int i=0; i<pixels.length; i++)
		{
			data[i] = pixelToColor(pixels[i], format);
			if(!transparency) { data[i] &=0x00FFFFFF; }
		}

		BufferedImage temp = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		temp.setRGB(0, 0, width, height, data, offset, scanlength);
		gc.drawImage(manipulateImage(temp, manipulation), x, y, null);
	}

	public void drawPolygon(int[] xPoints, int xOffset, int[] yPoints, int yOffset, int nPoints, int argbColor)
	{
		if (skipRasterDrawing()) return;
		int temp = color;
		int[] x = new int[nPoints];
		int[] y = new int[nPoints];

		setAlphaRGB(argbColor);

		for(int i=0; i<nPoints; i++)
		{
			x[i] = xPoints[xOffset+i];
			y[i] = yPoints[yOffset+i];
		}
		gc.drawPolygon(x, y, nPoints);
		setColor(temp);
	}

	public void drawTriangle(int x1, int y1, int x2, int y2, int x3, int y3, int argbColor)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("drawTriange");
		int temp = color;
		setAlphaRGB(argbColor);
		gc.drawPolygon(new int[]{x1,x2,x3}, new int[]{y1,y2,y3}, 3);
		setColor(temp);
	}

	public void fillPolygon(int[] xPoints, int xOffset, int[] yPoints, int yOffset, int nPoints, int argbColor)
	{
		if (skipRasterDrawing()) return;
		int temp = color;
		int[] x = new int[nPoints];
		int[] y = new int[nPoints];

		setAlphaRGB(argbColor);

		for(int i=0; i<nPoints; i++)
		{
			x[i] = xPoints[xOffset+i];
			y[i] = yPoints[yOffset+i];
		}
		gc.fillPolygon(x, y, nPoints);
		setColor(temp);
	}

	public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("fillTriangle"); // Found In Use
		gc.fillPolygon(new int[]{x1,x2,x3}, new int[]{y1,y2,y3}, 3);
	}

	public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3, int argbColor)
	{
		if (skipRasterDrawing()) return;
		//System.out.println("fillTriangle"); // Found In Use
		int temp = color;
		setAlphaRGB(argbColor);
		gc.fillPolygon(new int[]{x1,x2,x3}, new int[]{y1,y2,y3}, 3);
		setColor(temp);
	}

	public void getPixels(byte[] pixels, byte[] transparencyMask, int offset, int scanlength, int x, int y, int width, int height, int format)
	{
		System.out.println("getPixels A");
	}

	public void getPixels(int[] pixels, int offset, int scanlength, int x, int y, int width, int height, int format)
	{
		//System.out.println("getPixels B");
		canvas.getRGB(x, y, width, height, pixels, offset, scanlength);
	}

	public void getPixels(short[] pixels, int offset, int scanlength, int x, int y, int width, int height, int format)
	{
		//System.out.println("getPixels C"); // Found In Use
		int i = offset;
		for(int row=0; row<height; row++)
		{
			for (int col=0; col<width; col++)
			{
				pixels[i] = colorToShortPixel(canvas.getRGB(col + x, row + y), format);
				i++;
			}
		}
	}

	private int pixelToColor(short c, int format)
	{
		int a = 0xFF;
		int r = 0;
		int g = 0;
		int b = 0;
		switch(format)
		{
			case DirectGraphics.TYPE_USHORT_1555_ARGB:
				a = ((c>>15) & 0x01)*0xFF;
				r = (c>>10) & 0x1F; g = (c>>5) & 0x1F; b = c & 0x1F;
				r = (r<<3)|(r>>2); g = (g<<3)|(g>>2); b = (b<<3)|(b>>2);
				break;
			case DirectGraphics.TYPE_USHORT_444_RGB:
				r = (c>>8) & 0xF; g = (c>>4) & 0xF; b = c & 0xF;
				r = (r<<4)|r; g = (g<<4)|g; b = (b<<4)|b;
				break;
			case DirectGraphics.TYPE_USHORT_4444_ARGB:
				a = (c>>12) & 0xF; r = (c>>8) & 0xF; g = (c>>4) & 0xF; b = c & 0xF;
				a = (a<<4)|a; r = (r<<4)|r; g = (g<<4)|g; b = (b<<4)|b;
				break;
			case DirectGraphics.TYPE_USHORT_555_RGB:
				r = (c>>10) & 0x1F; g = (c>>5) & 0x1F; b = c & 0x1F;
				r = (r<<3)|(r>>2); g = (g<<3)|(g>>2); b = (b<<3)|(b>>2);
				break;
			case DirectGraphics.TYPE_USHORT_565_RGB:
				r = (c>>11) & 0x1F; g = (c>>5) & 0x3F; b = c & 0x1F;
				r = (r<<3)|(r>>2); g = (g<<2)|(g>>4); b = (b<<3)|(b>>2);
				break;
		}
		return (a<<24) | (r<<16) | (g<<8) | b;
	}

	private short colorToShortPixel(int c, int format)
	{
		int a = 0;
		int r = 0;
		int g = 0;
		int b = 0;
		int out = 0;
		switch(format)
		{
			case DirectGraphics.TYPE_USHORT_1555_ARGB:
				a=c>>>31; r=((c>>19)&0x1F); g=((c>>11)&0x1F); b=((c>>3)&0x1F);
				out=(a<<15)|(r<<10)|(g<<5)|b;
				break;
			case DirectGraphics.TYPE_USHORT_444_RGB:
				r=((c>>20)&0xF); g=((c>>12)&0xF); b=((c>>4)&0xF);
				out=(r<<8)|(g<<4)|b;
				break;
			case DirectGraphics.TYPE_USHORT_4444_ARGB:
				a=((c>>>28)&0xF); r=((c>>20)&0xF); g=((c>>12)&0xF); b=((c>>4)&0xF);
				out=(a<<12)|(r<<8)|(g<<4)|b;
				break;
			case DirectGraphics.TYPE_USHORT_555_RGB:
				r=((c>>19)&0x1F); g=((c>>11)&0x1F); b=((c>>3)&0x1F);
				out=(r<<10)|(g<<5)|b;
				break;
			case DirectGraphics.TYPE_USHORT_565_RGB:
				r=((c>>19)&0x1F); g=((c>>10)&0x3F); b=((c>>3)&0x1F);
				out=(r<<11)|(g<<5)|b;
				break;
		}
		return (short)out;
	}

	private BufferedImage manipulateImage(BufferedImage image, int manipulation)
	{
		final int HV = DirectGraphics.FLIP_HORIZONTAL | DirectGraphics.FLIP_VERTICAL;
		final int H90 = DirectGraphics.FLIP_HORIZONTAL | DirectGraphics.ROTATE_90;
		switch(manipulation)
		{
			case DirectGraphics.FLIP_HORIZONTAL:
				return PlatformImage.transformImage(image, Sprite.TRANS_MIRROR);
			case DirectGraphics.FLIP_VERTICAL: 
				return PlatformImage.transformImage(image, Sprite.TRANS_MIRROR_ROT180);
			case DirectGraphics.ROTATE_90: 
				return PlatformImage.transformImage(image, Sprite.TRANS_ROT270);
			case DirectGraphics.ROTATE_180:
				return PlatformImage.transformImage(image, Sprite.TRANS_ROT180);
			case DirectGraphics.ROTATE_270:
				return PlatformImage.transformImage(image, Sprite.TRANS_ROT90);
			case HV:
				return PlatformImage.transformImage(image, Sprite.TRANS_ROT180);
			case H90: 
				return PlatformImage.transformImage(PlatformImage.transformImage(image, Sprite.TRANS_MIRROR), Sprite.TRANS_ROT270);
			case 0: /* No Manipulation */ break;
			default:
				System.out.println("manipulateImage "+manipulation+" not defined");
		}
		return image;
	}

}
