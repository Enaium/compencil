// Copyright (c) 2026 Enaium. MIT license.

// Both devices consume the same six vertices per quad and indexed vec4 records.
// Positions are in clip space; local and device coordinates stay in display-list pixels.
class FloatStream {
    constructor() { this.data = new Float32Array(1024); this.length = 0; }
    append(...values) {
        const end = this.length + values.length;
        if (end > this.data.length) {
            const grown = new Float32Array(Math.max(end, this.data.length * 2));
            grown.set(this.data);
            this.data = grown;
        }
        this.data.set(values, this.length);
        this.length = end;
    }
    get view() { return this.data.subarray(0, this.length); }
}

const identity = [1, 0, 0, 1, 0, 0];
function color(argb) {
    return [(argb >>> 16 & 255) / 255, (argb >>> 8 & 255) / 255, (argb & 255) / 255, (argb >>> 24) / 255];
}
function transformGradient(matrix, kind, coords) {
    const [a, b, c, d, tx, ty] = matrix;
    const [x, y, value, unused] = coords;
    const map = (px, py) => [a * px + c * py + tx, b * px + d * py + ty];
    const center = map(x, y);
    if (kind === 1) {
        const end = map(x + value, y + unused);
        return [center[0], center[1], end[0] - center[0], end[1] - center[1]];
    }
    if (kind === 2) {
        return [center[0], center[1], value * Math.sqrt(Math.abs(a * d - b * c)), 0];
    }
    return [center[0], center[1], value + Math.atan2(b, a) * 180 / Math.PI, 0];
}

class Scene {
    constructor() {
        this.vertices = new FloatStream();
        this.records = new FloatStream();
        this.batches = [];
        this.clipStack = [];
        this.temporary = [];
        this.layers = [];
        this.root = this;
    }
    reset(width, height, device, root) {
        this.width = width; this.height = height; this.device = device;
        this.root = root || this;
        this.vertices.length = this.records.length = this.batches.length = this.clipStack.length = 0;
        this.layers.length = 0;
        if (!root) this.temporary.length = 0;
        this.clipIndex = -1;
        this.pathClip = null;
        this.matrix = identity;
        this.blendMode = 0;
        this.valid = true;
    }
    transform(a, b, c, d, tx, ty) { this.matrix = [a, b, c, d, tx, ty]; }
    blend(mode) { this.blendMode = mode; }
    clip(x, y, w, h, tl, tr, br, bl) {
        const previous = this.clipIndex;
        this.clipStack.push(previous);
        this.clipIndex = this.records.length / 4;
        this.pathClip = null;
        // Clips in the reference display list use device coordinates.
        this.records.append(x, y, w, h, tl, tr, br, bl, previous, 0, 0, 0);
    }
    clipPath(x, y, w, h, evenOdd) {
        const previous = this.clipIndex;
        this.clipStack.push(previous);
        const first = this.records.length / 4;
        this.clipIndex = first;
        // Row layout: [bounds], [firstEdge, count, evenOdd, 0], [previous, kind=1, 0, 0].
        this.records.append(x, y, w, h, first + 3, 0, evenOdd ? 1 : 0, 0, previous, 1, 0, 0);
        this.pathClip = { header: first + 1, count: 0 };
    }
    clipPathEdge(x1, y1, x2, y2) {
        this.records.append(x1, y1, x2, y2);
        if (this.pathClip) {
            this.records.data[this.pathClip.header * 4 + 1] = ++this.pathClip.count;
        }
    }
    popClip() {
        this.clipIndex = this.clipStack.pop();
        this.pathClip = null;
    }
    compositeLayer(layer) {
        const record = this.records.length / 4;
        this.records.append(layer.width, layer.height, 0, 3, 0, 0, 0, 0,
            1, 1, 1, layer.alpha, 0, 0, 0, 0, 0, 0, 0, 0, this.clipIndex, 0, 0, 0);
        const first = this.vertices.length / 9;
        const [a, b, c, d, tx, ty] = identity;
        const vertex = (lx, ly, s, t) => {
            const px = a * (layer.x + lx) + c * (layer.y + ly) + tx;
            const py = b * (layer.x + lx) + d * (layer.y + ly) + ty;
            this.vertices.append(px * 2 / this.width - 1, 1 - py * 2 / this.height, lx, ly, px, py, s, t, record);
        };
        vertex(0, 0, 0, 0); vertex(layer.width, 0, 1, 0); vertex(0, layer.height, 0, 1);
        vertex(0, layer.height, 0, 1); vertex(layer.width, 0, 1, 0); vertex(layer.width, layer.height, 1, 1);
        this.batches.push({ first, count: 6, id: layer.id, linear: true, layer, blend: layer.blendMode || 0 });
    }
    backdrop(x, y, width, height, sigmaX, sigmaY, tile) {
        if (width <= 0 || height <= 0 || (sigmaX <= 0 && sigmaY <= 0)) return;
        this.batches.push({first: 0, count: 0, id: -1, linear: false, blend: 0,
            backdrop: {x, y, width, height, sigmaX, sigmaY, tile}});
    }
    solid(argb, alpha) {
        this.tint = color(argb); this.tint[3] *= alpha;
        this.brush = [0, 0, 0, 0]; this.coords = [0, 0, 0, 0];
    }
    gradient(kind, x, y, dx, dy, tile, alpha) {
        this.tint = [1, 1, 1, alpha]; this.coords = [x, y, dx, dy];
        this.brush = [kind, this.records.length / 4, 0, tile];
    }
    stop(position, argb) {
        this.records.append(position, 0, 0, 0, ...color(argb));
        this.brush[2]++;
    }
    rect(x, y, w, h, tl, tr, br, bl, border) {
        this.quad(x, y, w, h, [tl, tr, br, bl], border, 0, 0, 0, 0, 1, 1, false);
    }
    image(id, x, y, w, h, u, v, uEnd, vEnd, linear, mask) {
        this.quad(x, y, w, h, [0, 0, 0, 0], 0, mask ? 2 : 1, id, u, v, uEnd, vEnd, linear);
    }
    quad(x, y, w, h, radii, border, mode, id, u, v, uEnd, vEnd, linear) {
        if (w <= 0 || h <= 0) return;
        const record = this.records.length / 4;
        this.records.append(w, h, border, mode, ...radii, ...this.tint, ...this.brush, ...this.coords, this.clipIndex, x, y, 0);
        const first = this.vertices.length / 9;
        const [a, b, c, d, tx, ty] = this.matrix;
        const vertex = (lx, ly, s, t) => {
            const px = a * (x + lx) + c * (y + ly) + tx, py = b * (x + lx) + d * (y + ly) + ty;
            this.vertices.append(px * 2 / this.width - 1, 1 - py * 2 / this.height, lx, ly, px, py, s, t, record);
        };
        vertex(0, 0, u, v); vertex(w, 0, uEnd, v); vertex(0, h, u, vEnd);
        vertex(0, h, u, vEnd); vertex(w, 0, uEnd, v); vertex(w, h, uEnd, vEnd);
        const previous = this.batches[this.batches.length - 1];
        if (previous && !previous.backdrop && !previous.layer && previous.id === id &&
            previous.linear === linear && previous.blend === this.blendMode &&
            this.blendMode <= 15) previous.count += 6;
        else this.batches.push({ first, count: 6, id, linear, blend: this.blendMode });
    }
    beginPath() {
        this.path = new Path2D(); this.left = this.top = Infinity; this.right = this.bottom = -Infinity;
    }
    point(x, y, move) {
        const [a, b, c, d, tx, ty] = this.matrix;
        const px = a * x + c * y + tx, py = b * x + d * y + ty;
        if (move) this.path.moveTo(px, py); else this.path.lineTo(px, py);
        this.left = Math.min(this.left, px); this.top = Math.min(this.top, py);
        this.right = Math.max(this.right, px); this.bottom = Math.max(this.bottom, py);
    }
    fillPath(evenOdd) {
        // Canvas 2D produces only coverage for a bounded path. The device applies
        // its brush, clip stack, alpha, and source-over ordering in the render pass.
        const x = Math.max(0, Math.floor(this.left)), y = Math.max(0, Math.floor(this.top));
        const w = Math.min(this.width, Math.ceil(this.right)) - x, h = Math.min(this.height, Math.ceil(this.bottom)) - y;
        if (w <= 0 || h <= 0) return;
        if (w > this.device.limit || h > this.device.limit) { this.root.valid = false; return; }
        const canvas = this.maskCanvas || (this.maskCanvas = document.createElement('canvas'));
        canvas.width = w; canvas.height = h;
        const ctx = canvas.getContext('2d', {willReadFrequently: true});
        if (!ctx) { this.root.valid = false; return; }
        ctx.translate(-x, -y); ctx.fill(this.path, evenOdd ? 'evenodd' : 'nonzero');
        const data = ctx.getImageData(0, 0, w, h).data;
        const id = -1 - this.root.temporary.length;
        this.root.temporary.push(id);
        this.upload(id, w, h, new Uint8Array(data.buffer, data.byteOffset, data.byteLength));
        const matrix = this.matrix;
        const coords = this.coords;
        if (this.brush[0] > 0 && !(matrix[0] === 1 && matrix[1] === 0 && matrix[2] === 0 &&
            matrix[3] === 1 && matrix[4] === 0 && matrix[5] === 0)) {
            this.coords = transformGradient(matrix, this.brush[0], coords);
        }
        this.matrix = identity;
        this.image(id, x, y, w, h, 0, 0, 1, 1, false, true);
        this.matrix = matrix;
        this.coords = coords;
    }
    upload(id, width, height, rgba) {
        if (width > this.device.limit || height > this.device.limit) { this.root.valid = false; return false; }
        this.device.upload(id, width, height, rgba);
        return true;
    }
    uploadCanvas(id, width, height, source) { return this.uploadExternal(id, width, height, source); }
    uploadImage(id, width, height, source) { return this.uploadExternal(id, width, height, source); }
    uploadVideo(id, width, height, source) { return this.uploadExternal(id, width, height, source); }
    uploadExternal(id, width, height, source) {
        if (width <= 0 || height <= 0) return false;
        if (width > this.device.limit || height > this.device.limit) { this.root.valid = false; return false; }
        return this.device.uploadExternal(id, width, height, source);
    }
    release(id) { this.device.release(id); }
    endFrame() {
        for (const id of this.temporary) this.device.release(id);
        this.temporary.length = 0;
    }
}
