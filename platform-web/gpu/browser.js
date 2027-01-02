// Copyright (c) 2026 Enaium. MIT license.

class BrowserGpu extends Scene {
    constructor(canvas, preference) {
        super();
        this.input = canvas;
        this.generation = 0;
        this.closed = false;
        this.active = null;
        this.top = new Scene();
        this.current = this.top;
        this.layerStack = [];
        this.nextLayerId = 0;
        this.fallback('pending');
        if (preference === 'Software') return;
        if (preference === 'WebGL2' || !navigator.gpu) this.startGl();
        else this.startGpu();
    }
    get limit() { return this.device ? this.device.limit : 4096; }
    transform(a, b, c, d, tx, ty) { this.current.transform(a, b, c, d, tx, ty); }
    blend(mode) { this.current.blend(mode); }
    clip(x, y, w, h, tl, tr, br, bl) { this.current.clip(x, y, w, h, tl, tr, br, bl); }
    clipPath(x, y, w, h, evenOdd) { this.current.clipPath(x, y, w, h, evenOdd); }
    clipPathEdge(x1, y1, x2, y2) { this.current.clipPathEdge(x1, y1, x2, y2); }
    popClip() { this.current.popClip(); }
    layerBegin(x, y, width, height, filter, sigmaX, sigmaY, tile, alpha) {
        const parent = this.current;
        const layer = {
            id: this.nextLayerId++, x, y, width, height, filter, sigmaX, sigmaY, tile, alpha,
            matrix: null, offsetX: 0, offsetY: 0, blendMode: 0, child: null, progressive: null,
        };
        const child = new Scene();
        layer.child = child;
        parent.layers.push(layer);
        child.reset(width, height, parent.device, parent.root);
        this.current = child;
        this.layerStack.push({ parent, layer });
    }
    layerProgressive(kind, startX, startY, endX, endY, falloff, grain, maxRadius, stops) {
        const entry = this.layerStack[this.layerStack.length - 1];
        if (entry) {
            entry.layer.progressive = {
                kind, startX, startY, endX, endY, falloff, grain, maxRadius, stops,
                stopCount: Math.floor(stops.length / 2),
            };
        }
    }
    layerMatrix(matrix) {
        const entry = this.layerStack[this.layerStack.length - 1];
        if (entry) entry.layer.matrix = matrix;
    }
    layerOffset(x, y) {
        const entry = this.layerStack[this.layerStack.length - 1];
        if (entry) { entry.layer.offsetX = x; entry.layer.offsetY = y; }
    }
    layerBlend(mode) {
        const entry = this.layerStack[this.layerStack.length - 1];
        if (entry) entry.layer.blendMode = mode;
    }
    layerEnd() {
        const entry = this.layerStack.pop();
        if (!entry) return;
        this.current = entry.parent;
        entry.parent.compositeLayer(entry.layer);
    }
    solid(argb, alpha) { this.current.solid(argb, alpha); }
    gradient(kind, x, y, dx, dy, tile, alpha) { this.current.gradient(kind, x, y, dx, dy, tile, alpha); }
    stop(position, argb) { this.current.stop(position, argb); }
    rect(x, y, w, h, tl, tr, br, bl, border) { this.current.rect(x, y, w, h, tl, tr, br, bl, border); }
    upload(id, width, height, rgba) { return this.current.upload(id, width, height, rgba); }
    uploadCanvas(id, width, height, source) { return this.current.uploadCanvas(id, width, height, source); }
    uploadImage(id, width, height, source) { return this.current.uploadImage(id, width, height, source); }
    uploadVideo(id, width, height, source) { return this.current.uploadVideo(id, width, height, source); }
    release(id) { this.current.release(id); }
    image(id, x, y, w, h, u, v, uEnd, vEnd, linear, mask) {
        this.current.image(id, x, y, w, h, u, v, uEnd, vEnd, linear, mask);
    }
    beginPath() { this.current.beginPath(); }
    point(x, y, move) { this.current.point(x, y, move); }
    fillPath(evenOdd) { this.current.fillPath(evenOdd); }
    backdrop(x, y, width, height, sigmaX, sigmaY, tile) {
        this.current.backdrop(x, y, width, height, sigmaX, sigmaY, tile);
    }
    newCanvas() {
        const canvas = document.createElement('canvas');
        canvas.style.cssText = 'display:none;position:absolute;left:0;top:0;width:100%;height:100%;pointer-events:none';
        canvas.setAttribute('aria-hidden', 'true');
        return canvas;
    }
    activate(engine) {
        this.active = engine; this.generation++;
        this.input.parentNode.appendChild(engine.canvas);
    }
    startGpu() {
        openGpu(this.newCanvas()).then(engine => {
            if (this.closed) { if (engine) engine.close(); return; }
            if (engine) {
                this.activate(engine);
                const lost = () => {
                    if (this.active !== engine) return;
                    this.drop(); this.fallback('pending'); this.startGl();
                };
                engine.device.lost.then(lost);
                engine.device.addEventListener('uncapturederror', event => {
                    console.warn('Compencil WebGPU:', event.error.message); lost();
                });
                return;
            }
            this.startGl();
        }).catch(error => {
            console.warn('Compencil WebGPU:', error.message);
            if (!this.closed) this.startGl();
        });
    }
    startGl() {
        const canvas = this.newCanvas();
        const restore = () => {
            if (this.closed) return;
            try { const engine = openGl(canvas); if (engine) this.activate(engine); }
            catch (error) { console.warn('Compencil WebGL2:', error.message); }
        };
        canvas.addEventListener('webglcontextlost', event => {
            event.preventDefault();
            if (this.active && this.active.canvas === canvas) { this.drop(); this.fallback('pending'); }
        });
        canvas.addEventListener('webglcontextrestored', restore);
        // Keep the lost canvas reachable until restoration or host disposal.
        this.glCanvas = canvas;
        restore();
    }
    drop() {
        const engine = this.active;
        this.active = this.device = null;
        this.current = this.top;
        this.layerStack.length = 0;
        if (this.top) this.top.layers.length = 0;
        this.generation++;
        if (engine) { engine.canvas.remove(); engine.close(); }
    }
    abandon() {
        const retryGl = this.active && this.active.name === 'webgpu';
        this.drop();
        if (retryGl && !this.closed) this.startGl();
    }
    begin(width, height) {
        const engine = this.active;
        if (!engine || width > engine.limit || height > engine.limit) return false;
        if (engine.canvas.width !== width) engine.canvas.width = width;
        if (engine.canvas.height !== height) engine.canvas.height = height;
        this.device = engine;
        this.top.reset(width, height, engine);
        this.current = this.top;
        this.layerStack.length = 0;
        this.nextLayerId = 0;
        return true;
    }
    finish() {
        try {
            if (!this.top || !this.top.valid || !this.device.render(this.top)) return false;
            this.input.style.opacity = '0';
            this.active.canvas.style.display = 'block';
            this.input.dataset.compencilRenderer = this.active.name;
            return true;
        } finally { if (this.top) this.top.endFrame(); }
    }
    fallback(name) {
        if (this.active) this.active.canvas.style.display = 'none';
        this.input.style.opacity = '1';
        this.input.dataset.compencilRenderer = name;
    }
    close() {
        this.closed = true;
        this.fallback('closed');
        this.top.maskCanvas = null;
        this.drop();
        this.glCanvas = null;
    }
}
