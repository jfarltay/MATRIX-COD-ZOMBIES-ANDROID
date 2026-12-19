package com.matrix.codzombies;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

/** Original non-graphic zombie mascot artwork drawn locally; no network asset required. */
public final class ZombieArtView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    public ZombieArtView(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight(), s = Math.min(w, h);
        c.save();
        c.translate((w-s)/2f, (h-s)/2f);
        c.scale(s/120f, s/120f);

        p.setShader(new LinearGradient(0,0,120,120,0xff260d16,0xff05070b,Shader.TileMode.CLAMP));
        c.drawRoundRect(2,2,118,118,18,18,p);
        p.setShader(null);
        p.setColor(0xff4b5350); c.drawOval(27,18,93,103,p);
        p.setColor(0xff252d2b); c.drawOval(18,48,34,75,p); c.drawOval(86,48,102,75,p);
        p.setColor(0xff171c1c); c.drawOval(30,7,90,39,p);
        p.setColor(0xff72766a); c.drawRoundRect(30,26,90,91,22,22,p);
        p.setColor(0xff303936); c.drawOval(35,40,60,58,p); c.drawOval(60,40,85,58,p);
        p.setColor(0xffe52a35); p.setShadowLayer(9,0,0,0xffff1729);
        c.drawOval(40,45,55,53,p); c.drawOval(65,45,80,53,p);
        p.clearShadowLayer();
        p.setColor(0xff0b0e10); c.drawOval(45,46,51,51,p); c.drawOval(70,46,76,51,p);
        p.setColor(0xff202625); c.drawRoundRect(48,57,72,75,7,7,p);
        p.setColor(0xffd5d0b5); c.drawRect(51,65,57,70,p); c.drawRect(63,65,69,70,p);
        p.setColor(0xff8e202b); c.drawRoundRect(38,83,82,90,4,4,p);
        p.setColor(0xffff3442); p.setStrokeWidth(2); c.drawLine(14,105,106,105,p);
        c.restore();
    }
}
