// Copyright (c) 2026 Enaium. MIT license.

function openGl(canvas) {
    const gl = canvas.getContext('webgl2', {alpha: true, premultipliedAlpha: true, depth: false, stencil: false});
    if (!gl || gl.isContextLost()) return null;
    const program = gl.createProgram();
    const vertices = gl.createBuffer(), records = gl.createTexture();
    const images = new Map();
    const limit = gl.getParameter(gl.MAX_TEXTURE_SIZE);
    function close() {
        for (const texture of images.values()) gl.deleteTexture(texture);
        images.clear(); gl.deleteTexture(records); gl.deleteBuffer(vertices); gl.deleteProgram(program);
    }
    function textureParameters(filter) {
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, filter);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, filter);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    }
    function upload(id, width, height, rgba) {
        let texture = images.get(id);
        if (!texture) { texture = gl.createTexture(); images.set(id, texture); }
        gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, texture);
        textureParameters(gl.NEAREST);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, rgba);
    }
    try {
        for (const [type, source] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
            const shader = gl.createShader(type);
            gl.shaderSource(shader, source); gl.compileShader(shader);
            if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
                const reason = gl.getShaderInfoLog(shader); gl.deleteShader(shader); throw Error(reason);
            }
            gl.attachShader(program, shader); gl.deleteShader(shader);
        }
        gl.linkProgram(program);
        if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw Error(gl.getProgramInfoLog(program));
        gl.useProgram(program);
        gl.uniform1i(gl.getUniformLocation(program, 'image'), 0);
        gl.uniform1i(gl.getUniformLocation(program, 'records'), 1);
        gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
        for (let i = 0; i < 5; ++i) {
            gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, i === 4 ? 1 : 2, gl.FLOAT, false, 36, i * 8);
        }
        gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
        gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, records); textureParameters(gl.NEAREST);
        upload(0, 1, 1, new Uint8Array([255, 255, 255, 255]));
    } catch (error) { close(); throw error; }
    let padding = new Float32Array(0);
    return {
        canvas, limit, name: 'webgl2', close, upload,
        release(id) { gl.deleteTexture(images.get(id)); images.delete(id); },
        render(scene) {
            const count = scene.records.length / 4;
            const width = Math.min(limit, Math.max(1, count)), height = Math.ceil(count / width);
            if (height > limit || gl.isContextLost()) return false;
            if (gl.drawingBufferWidth !== scene.width || gl.drawingBufferHeight !== scene.height) return false;
            gl.viewport(0, 0, canvas.width, canvas.height); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT);
            if (scene.batches.length) {
                gl.bufferData(gl.ARRAY_BUFFER, scene.vertices.view, gl.STREAM_DRAW);
                gl.activeTexture(gl.TEXTURE1);
                let data = scene.records.view;
                if (width * height !== count) {
                    if (padding.length < width * height * 4) padding = new Float32Array(width * height * 4);
                    padding.set(data); data = padding;
                }
                gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA32F, width, height, 0, gl.RGBA, gl.FLOAT, data);
                gl.activeTexture(gl.TEXTURE0);
                for (const batch of scene.batches) {
                    gl.bindTexture(gl.TEXTURE_2D, images.get(batch.id)); textureParameters(batch.linear ? gl.LINEAR : gl.NEAREST);
                    gl.drawArrays(gl.TRIANGLES, batch.first, batch.count);
                }
            }
            const error = gl.getError();
            if (error === gl.CONTEXT_LOST_WEBGL) return false;
            if (error !== gl.NO_ERROR) throw Error('WebGL submission failed with error ' + error);
            return true;
        },
    };
}
