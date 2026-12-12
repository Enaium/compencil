// Copyright (c) 2026 Enaium. MIT license.

class BrowserGpu extends Scene {
    constructor(canvas, preference) {
        super();
        this.input = canvas;
        this.generation = 0;
        this.closed = false;
        this.active = null;
        this.fallback('pending');
        if (preference === 'Software') return;
        if (preference === 'WebGL2' || !navigator.gpu) this.startGl();
        else this.startGpu();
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
        this.temporary.length = 0;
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
        this.reset(width, height, engine);
        return true;
    }
    finish() {
        try {
            if (!this.valid || !this.device.render(this)) return false;
            this.input.style.opacity = '0';
            this.active.canvas.style.display = 'block';
            this.input.dataset.compencilRenderer = this.active.name;
            return true;
        } finally { this.endFrame(); }
    }
    fallback(name) {
        if (this.active) this.active.canvas.style.display = 'none';
        this.input.style.opacity = '1';
        this.input.dataset.compencilRenderer = name;
    }
    close() {
        this.closed = true;
        this.fallback('closed');
        this.drop();
        this.glCanvas = null;
        this.maskCanvas = null;
    }
}
