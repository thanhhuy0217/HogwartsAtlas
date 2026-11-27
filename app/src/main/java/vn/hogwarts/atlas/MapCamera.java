package vn.hogwarts.atlas;

/** Translation is expressed in local view pixels, zoom is relative to fit-to-view. */
final class MapCamera {
    static final float MAX_ZOOM = 16f;
    static final float ROOM_DETAIL_ZOOM = 1.85f;
    int width, height;
    float fit = 1, zoom = 1, tx, ty;

    // The six floor plans span x=65..483. Leave a margin around their labels.
    private static final float PLAN_LEFT = 50, PLAN_RIGHT = 498;

    float overviewX() {
        float spareWidth = Campus.WIDTH - width / fit;
        return Campus.WIDTH / 2 + Math.max(0, Math.min(14, spareWidth / 2));
    }

    float scale() { return fit * zoom; }
    float worldX(float x) { return (x - tx) / scale(); }
    float worldY(float y) { return (y - ty) / scale(); }
    float screenX(float x) { return x * scale() + tx; }
    float screenY(float y) { return y * scale() + ty; }

    void resize(int w, int h) {
        boolean firstLayout = width <= 0 || height <= 0;
        float oldX = width == 0 ? Campus.WIDTH / 2 : worldX(width / 2f);
        float oldY = height == 0 ? Campus.HEIGHT / 2 : worldY(height / 2f);
        width = w;
        height = h;
        if (w <= 0 || h <= 0) return;
        fit = Math.min(w / (PLAN_RIGHT - PLAN_LEFT), h / Campus.HEIGHT);
        center(zoom, firstLayout ? overviewX() : oldX, oldY);
    }
    void center(float relativeZoom, float worldX, float worldY) {
        zoom = clamp(relativeZoom, 1, MAX_ZOOM);
        tx = width / 2f - worldX * scale();
        ty = height / 2f - worldY * scale();
        constrain();
    }
    void pinch(float factor, float fromX, float fromY, float toX, float toY) {
        float anchorX = worldX(fromX), anchorY = worldY(fromY);
        zoom = clamp(zoom * factor, 1, MAX_ZOOM);
        tx = toX - anchorX * scale();
        ty = toY - anchorY * scale();
        constrain();
    }
    void pan(float dx, float dy) {
        tx += dx;
        ty += dy;
        constrain();
    }
    private void constrain() {
        tx = edge(tx, width, Campus.WIDTH * scale());
        ty = edge(ty, height, Campus.HEIGHT * scale());
    }
    private float edge(float offset, int viewSize, float contentSize) {
        // Treat the initial letterbox as part of the fit view. Re-centering a short
        // axis after every pinch sample would slide the object under the fingers.
        float pad = Math.max(0, (viewSize * zoom - contentSize) / 2f);
        float visible = Math.min(viewSize, contentSize) * .25f;
        float min = Math.max(viewSize - contentSize - pad, visible - contentSize);
        float max = Math.min(pad, viewSize - visible);
        return clamp(offset, min, max);
    }
    private static float clamp(float x, float lo, float hi) { return Math.max(lo, Math.min(hi, x)); }
}

