package vn.hogwarts.atlas;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/** Brass gimbal rings surrounding a turning hourglass, in a 24-unit view box. */
final class TimeTurner extends Drawable {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path glass = new Path();
    float progress;

    TimeTurner(int size) {
        setBounds(0, 0, size, size);
        glass.moveTo(9,7); glass.lineTo(15,7); glass.lineTo(9,17);
        glass.lineTo(15,17); glass.close();
    }

    @Override public void draw(Canvas canvas) {
        canvas.save();
        canvas.translate(getBounds().left,getBounds().top);
        canvas.scale(getBounds().width()/24f,getBounds().height()/24f);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(1.3f);
        ink.setColor(0xff896833);
        canvas.save();
        canvas.rotate(24+180*progress,12,12);
        canvas.drawOval(2,1.5f,22,22.5f,ink);
        canvas.restore();
        canvas.save();
        canvas.rotate(-28-180*progress,12,12);
        canvas.drawOval(4,2,20,22,ink);
        canvas.restore();
        canvas.rotate(180*progress,12,12);
        ink.setColor(AtlasActivity.WINE);
        canvas.drawPath(glass,ink);
        ink.setStyle(Paint.Style.FILL);
        canvas.drawOval(10.5f,14.5f,13.5f,16.5f,ink);
        canvas.restore();
    }

    @Override public void setAlpha(int alpha) { ink.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter filter) { ink.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}