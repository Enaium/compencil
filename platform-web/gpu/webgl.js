// Copyright (c) 2026 Enaium. MIT license.

function openGl(canvas) {
    const gl = canvas.getContext('webgl2', {alpha: true, premultipliedAlpha: true, depth: false, stencil: false});
    if (!gl || gl.isContextLost()) return null;
    const program = gl.createProgram();
    const vertices = gl.createBuffer(), records = gl.createTexture();
    const images = new Map();
    const layerCache = new Map();
    const limit = gl.getParameter(gl.MAX_TEXTURE_SIZE);
    function deleteLayerTargets(entry) {
        if (entry.base) { gl.deleteFramebuffer(entry.base.framebuffer); gl.deleteTexture(entry.base.texture); }
        if (entry.scratch) { gl.deleteFramebuffer(entry.scratch.framebuffer); gl.deleteTexture(entry.scratch.texture); }
        entry.base = entry.scratch = entry.output = null;
    }
    function close() {
        for (const texture of images.values()) gl.deleteTexture(texture);
        images.clear(); gl.deleteTexture(records); gl.deleteBuffer(vertices); gl.deleteProgram(program);
        for (const entry of layerCache.values()) deleteLayerTargets(entry);
        layerCache.clear();
        deleteBackdropTargets(); if (backdropProgram) gl.deleteProgram(backdropProgram);
        if (copyProgram) gl.deleteProgram(copyProgram); if (filterProgram) gl.deleteProgram(filterProgram);
        if (progressiveProgram) gl.deleteProgram(progressiveProgram);
        if (blendProgram) gl.deleteProgram(blendProgram);
        for (const entry of blendTargets.values()) {
            for (const target of [entry.source, entry.a, entry.b]) {
                gl.deleteFramebuffer(target.framebuffer); gl.deleteTexture(target.texture);
            }
        }
        blendTargets.clear();
        if (fullscreen) gl.deleteBuffer(fullscreen);
    }
    function textureParameters(filter, wrap) {
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, filter);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, filter);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, wrap || gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, wrap || gl.CLAMP_TO_EDGE);
    }
    function upload(id, width, height, rgba) {
        let texture = images.get(id);
        if (!texture) { texture = gl.createTexture(); images.set(id, texture); }
        gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, texture);
        textureParameters(gl.NEAREST);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, rgba);
    }
    function uploadExternal(id, width, height, source) {
        try {
            let texture = images.get(id);
            if (!texture) { texture = gl.createTexture(); images.set(id, texture); }
            gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, texture);
            textureParameters(gl.NEAREST);
            gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
            gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
            return gl.getError() === gl.NO_ERROR;
        } catch (error) {
            for (let i = 0; i < 4 && gl.getError() !== gl.NO_ERROR; i++) {}
            return false;
        }
    }
    function compileProgram(vertexSource, fragmentSource) {
        const result = gl.createProgram();
        for (const [type, source] of [[gl.VERTEX_SHADER, vertexSource], [gl.FRAGMENT_SHADER, fragmentSource]]) {
            const shader = gl.createShader(type);
            gl.shaderSource(shader, source); gl.compileShader(shader);
            if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
                const reason = gl.getShaderInfoLog(shader); gl.deleteShader(shader);
                gl.deleteProgram(result); throw Error(reason);
            }
            gl.attachShader(result, shader); gl.deleteShader(shader);
        }
        gl.linkProgram(result);
        if (!gl.getProgramParameter(result, gl.LINK_STATUS)) {
            const reason = gl.getProgramInfoLog(result); gl.deleteProgram(result); throw Error(reason);
        }
        return result;
    }
    let backdropProgram, copyProgram, filterProgram, progressiveProgram, blendProgram, fullscreen, backdropProgramSource, backdropProgramTexel, backdropProgramRadius, copyProgramSource;
    let filterProgramSource, filterProgramTexel, filterProgramOffset, filterProgramKind, filterProgramRows, filterProgramBias;
    let progressiveProgramSource, progressiveProgramSize, progressiveProgramKind, progressiveProgramP0, progressiveProgramP1;
    let progressiveProgramFalloff, progressiveProgramGrain, progressiveProgramMaxRadius, progressiveProgramStopCount, progressiveProgramStops, progressiveProgramApplyGrain;
    let blendProgramSource, blendProgramDestination, blendProgramParams;
    let backdropFramebuffer = 0, backdropTexture = null, captureTexture = null, backdropWidth = 0, backdropHeight = 0;
    const blendTargets = new Map();
    let usedBlendTargets = new Set();
    function deleteBlendTargets(entry) {
        for (const target of [entry.source, entry.a, entry.b]) {
            gl.deleteFramebuffer(target.framebuffer);
            gl.deleteTexture(target.texture);
        }
    }
    function borrowBlendTargets(width, height) {
        const w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        const key = w + 'x' + h;
        usedBlendTargets.add(key);
        let entry = blendTargets.get(key);
        if (!entry) {
            entry = {width: w, height: h, source: createRenderTarget(w, h), a: createRenderTarget(w, h), b: createRenderTarget(w, h)};
            blendTargets.set(key, entry);
        }
        return entry;
    }
    function deleteBackdropTargets() {
        if (backdropFramebuffer) gl.deleteFramebuffer(backdropFramebuffer);
        if (backdropTexture) gl.deleteTexture(backdropTexture);
        if (captureTexture) gl.deleteTexture(captureTexture);
        backdropFramebuffer = 0; backdropTexture = captureTexture = null;
        backdropWidth = backdropHeight = 0;
    }
    function ensureBackdropTargets(width, height) {
        if (backdropTexture && captureTexture && backdropFramebuffer &&
            backdropWidth === width && backdropHeight === height) return;
        deleteBackdropTargets();
        captureTexture = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_2D, captureTexture);
        textureParameters(gl.LINEAR);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, null);
        backdropTexture = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_2D, backdropTexture);
        textureParameters(gl.LINEAR);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, null);
        backdropFramebuffer = gl.createFramebuffer();
        gl.bindFramebuffer(gl.FRAMEBUFFER, backdropFramebuffer);
        gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, backdropTexture, 0);
        const status = gl.checkFramebufferStatus(gl.FRAMEBUFFER);
        gl.bindFramebuffer(gl.FRAMEBUFFER, null);
        if (status !== gl.FRAMEBUFFER_COMPLETE) throw Error('WebGL backdrop framebuffer is incomplete: ' + status);
        backdropWidth = width; backdropHeight = height;
    }
    function bindSceneVertices() {
        gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
        for (let i = 0; i < 5; ++i) {
            gl.enableVertexAttribArray(i);
            gl.vertexAttribPointer(i, i === 4 ? 1 : 2, gl.FLOAT, false, 36, i * 8);
        }
        gl.useProgram(program);
    }
    function drawFullscreen(program) {
        gl.bindBuffer(gl.ARRAY_BUFFER, fullscreen);
        gl.enableVertexAttribArray(0);
        gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
        gl.useProgram(program);
        gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    }
    function applyBackdrop(targetFramebuffer, width, height, backdrop) {
        const bounds = backdrop;
        const x = Math.max(0, Math.floor(bounds.x));
        const y = Math.max(0, Math.floor(bounds.y));
        const right = Math.min(width, Math.ceil(bounds.x + bounds.width));
        const bottom = Math.min(height, Math.ceil(bounds.y + bounds.height));
        if (right <= x || bottom <= y) return;
        ensureBackdropTargets(width, height);
        gl.disable(gl.BLEND);
        gl.disable(gl.SCISSOR_TEST);
        gl.bindFramebuffer(gl.FRAMEBUFFER, targetFramebuffer);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, captureTexture);
        gl.copyTexImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 0, 0, width, height, 0);
        gl.bindFramebuffer(gl.FRAMEBUFFER, backdropFramebuffer);
        gl.viewport(0, 0, width, height);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, captureTexture);
        textureParameters(gl.LINEAR, wrapForTile(bounds.tile));
        gl.useProgram(backdropProgram);
        gl.uniform1i(backdropProgramSource, 0);
        gl.uniform2f(backdropProgramTexel, 1 / width, 1 / height);
        gl.uniform2f(backdropProgramRadius, Math.max(0.5, bounds.sigmaX), Math.max(0.5, bounds.sigmaY));
        drawFullscreen(backdropProgram);
        gl.bindFramebuffer(gl.FRAMEBUFFER, targetFramebuffer);
        gl.viewport(0, 0, width, height);
        gl.enable(gl.SCISSOR_TEST);
        gl.scissor(x, height - bottom, right - x, bottom - y);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, backdropTexture);
        textureParameters(gl.LINEAR, gl.CLAMP_TO_EDGE);
        gl.useProgram(copyProgram);
        gl.uniform1i(copyProgramSource, 0);
        drawFullscreen(copyProgram);
        gl.disable(gl.SCISSOR_TEST);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
        gl.activeTexture(gl.TEXTURE0);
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
        backdropProgram = compileProgram(backdropVertex, backdropFragment);
        copyProgram = compileProgram(backdropVertex, copyFragment);
        filterProgram = compileProgram(backdropVertex, filterFragment);
        progressiveProgram = compileProgram(backdropVertex, progressiveFragment);
        blendProgram = compileProgram(backdropVertex, blendFragment);
        filterProgramSource = gl.getUniformLocation(filterProgram, 'source');
        filterProgramTexel = gl.getUniformLocation(filterProgram, 'texel');
        filterProgramOffset = gl.getUniformLocation(filterProgram, 'offset');
        filterProgramKind = gl.getUniformLocation(filterProgram, 'kind');
        filterProgramRows = [0, 1, 2, 3].map(i => gl.getUniformLocation(filterProgram, 'rows[' + i + ']'));
        filterProgramBias = gl.getUniformLocation(filterProgram, 'bias');
        progressiveProgramSource = gl.getUniformLocation(progressiveProgram, 'source');
        progressiveProgramSize = gl.getUniformLocation(progressiveProgram, 'size');
        progressiveProgramKind = gl.getUniformLocation(progressiveProgram, 'kind');
        progressiveProgramP0 = gl.getUniformLocation(progressiveProgram, 'p0');
        progressiveProgramP1 = gl.getUniformLocation(progressiveProgram, 'p1');
        progressiveProgramFalloff = gl.getUniformLocation(progressiveProgram, 'falloff');
        progressiveProgramGrain = gl.getUniformLocation(progressiveProgram, 'grain');
        progressiveProgramMaxRadius = gl.getUniformLocation(progressiveProgram, 'maxRadius');
        progressiveProgramStopCount = gl.getUniformLocation(progressiveProgram, 'stopCount');
        progressiveProgramStops = gl.getUniformLocation(progressiveProgram, 'stops[0]');
        progressiveProgramApplyGrain = gl.getUniformLocation(progressiveProgram, 'applyGrain');
        blendProgramSource = gl.getUniformLocation(blendProgram, 'sourceTexture');
        blendProgramDestination = gl.getUniformLocation(blendProgram, 'destinationTexture');
        blendProgramParams = gl.getUniformLocation(blendProgram, 'params');
        backdropProgramSource = gl.getUniformLocation(backdropProgram, 'source');
        backdropProgramTexel = gl.getUniformLocation(backdropProgram, 'texel');
        backdropProgramRadius = gl.getUniformLocation(backdropProgram, 'radius');
        copyProgramSource = gl.getUniformLocation(copyProgram, 'source');
        fullscreen = gl.createBuffer();
        gl.bindBuffer(gl.ARRAY_BUFFER, fullscreen);
        gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
        bindSceneVertices();
    } catch (error) { close(); throw error; }
    let padding = new Float32Array(0);
    function wrapForTile(tile) {
        if (tile === 1) return gl.REPEAT;
        if (tile === 2) return gl.MIRRORED_REPEAT;
        return gl.CLAMP_TO_EDGE;
    }
    function applyBlend(mode) {
        switch (mode) {
            case 1: gl.blendFuncSeparate(gl.ZERO, gl.ZERO, gl.ZERO, gl.ZERO); break;
            case 2: gl.blendFuncSeparate(gl.ONE, gl.ZERO, gl.ONE, gl.ZERO); break;
            case 3: gl.blendFuncSeparate(gl.ZERO, gl.ONE, gl.ZERO, gl.ONE); break;
            case 4: gl.blendFuncSeparate(gl.ONE_MINUS_DST_ALPHA, gl.ONE, gl.ONE_MINUS_DST_ALPHA, gl.ONE); break;
            case 5: gl.blendFuncSeparate(gl.DST_ALPHA, gl.ZERO, gl.DST_ALPHA, gl.ZERO); break;
            case 6: gl.blendFuncSeparate(gl.ZERO, gl.SRC_ALPHA, gl.ZERO, gl.SRC_ALPHA); break;
            case 7: gl.blendFuncSeparate(gl.ONE_MINUS_DST_ALPHA, gl.ZERO, gl.ONE_MINUS_DST_ALPHA, gl.ZERO); break;
            case 8: gl.blendFuncSeparate(gl.ZERO, gl.ONE_MINUS_SRC_ALPHA, gl.ZERO, gl.ONE_MINUS_SRC_ALPHA); break;
            case 9: gl.blendFuncSeparate(gl.DST_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.DST_ALPHA, gl.ONE_MINUS_SRC_ALPHA); break;
            case 10: gl.blendFuncSeparate(gl.ONE_MINUS_DST_ALPHA, gl.SRC_ALPHA, gl.ONE_MINUS_DST_ALPHA, gl.SRC_ALPHA); break;
            case 11: gl.blendFuncSeparate(gl.ONE_MINUS_DST_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE_MINUS_DST_ALPHA, gl.ONE_MINUS_SRC_ALPHA); break;
            case 12: gl.blendFuncSeparate(gl.ONE, gl.ONE, gl.ONE, gl.ONE); break;
            case 13: gl.blendFuncSeparate(gl.DST_COLOR, gl.ZERO, gl.DST_ALPHA, gl.ZERO); break;
            case 14: gl.blendFuncSeparate(gl.DST_COLOR, gl.ONE_MINUS_SRC_ALPHA, gl.DST_ALPHA, gl.ONE_MINUS_SRC_ALPHA); break;
            case 15: gl.blendFuncSeparate(gl.ONE, gl.ONE_MINUS_SRC_COLOR, gl.ONE, gl.ONE_MINUS_SRC_ALPHA); break;
            default: gl.blendFuncSeparate(gl.ONE, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA); break;
        }
    }
    function createRenderTarget(width, height) {
        const texture = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_2D, texture);
        textureParameters(gl.NEAREST);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, width, height, 0, gl.RGBA, gl.UNSIGNED_BYTE, null);
        const framebuffer = gl.createFramebuffer();
        gl.bindFramebuffer(gl.FRAMEBUFFER, framebuffer);
        gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, texture, 0);
        const status = gl.checkFramebufferStatus(gl.FRAMEBUFFER);
        gl.bindFramebuffer(gl.FRAMEBUFFER, null);
        if (status !== gl.FRAMEBUFFER_COMPLETE) {
            gl.deleteFramebuffer(framebuffer); gl.deleteTexture(texture);
            throw Error('WebGL layer framebuffer is incomplete: ' + status);
        }
        return {texture, framebuffer, width, height};
    }
    function ensureLayerTargets(layer) {
        const width = Math.max(1, Math.round(layer.width)), height = Math.max(1, Math.round(layer.height));
        let entry = layerCache.get(layer.id);
        if (entry && (entry.width !== width || entry.height !== height)) {
            deleteLayerTargets(entry); entry = null;
        }
        if (!entry) {
            entry = {width, height, base: createRenderTarget(width, height), scratch: null, output: null};
            layerCache.set(layer.id, entry);
        }
        return entry;
    }
    function blurPass(source, destination, width, height, sigmaX, sigmaY, tile) {
        gl.bindFramebuffer(gl.FRAMEBUFFER, destination.framebuffer);
        gl.viewport(0, 0, width, height);
        gl.disable(gl.BLEND);
        gl.disable(gl.SCISSOR_TEST);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, source.texture);
        textureParameters(gl.LINEAR, wrapForTile(tile));
        gl.useProgram(backdropProgram);
        gl.uniform1i(backdropProgramSource, 0);
        gl.uniform2f(backdropProgramTexel, 1 / width, 1 / height);
        gl.uniform2f(backdropProgramRadius, sigmaX, sigmaY);
        drawFullscreen(backdropProgram);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    }
    function progressivePass(source, destination, width, height, layer, grainPass) {
        const spec = layer.progressive;
        gl.bindFramebuffer(gl.FRAMEBUFFER, destination.framebuffer);
        gl.viewport(0, 0, width, height);
        gl.disable(gl.BLEND);
        gl.disable(gl.SCISSOR_TEST);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, source.texture);
        textureParameters(gl.LINEAR, wrapForTile(layer.tile));
        gl.useProgram(progressiveProgram);
        gl.uniform1i(progressiveProgramSource, 0);
        gl.uniform2f(progressiveProgramSize, width, height);
        gl.uniform1i(progressiveProgramKind, spec.kind);
        gl.uniform2f(progressiveProgramP0, spec.startX, spec.startY);
        gl.uniform2f(progressiveProgramP1, spec.endX, spec.endY);
        gl.uniform1f(progressiveProgramFalloff, spec.falloff);
        gl.uniform1f(progressiveProgramGrain, spec.grain);
        gl.uniform1f(progressiveProgramMaxRadius, spec.maxRadius);
        gl.uniform1i(progressiveProgramStopCount, spec.stopCount);
        gl.uniform2fv(progressiveProgramStops, spec.stops);
        gl.uniform1f(progressiveProgramApplyGrain, grainPass ? 1 : 0);
        drawFullscreen(progressiveProgram);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    }
    function filterPass(source, destination, width, height, layer) {
        gl.bindFramebuffer(gl.FRAMEBUFFER, destination.framebuffer);
        gl.viewport(0, 0, width, height);
        gl.disable(gl.BLEND);
        gl.disable(gl.SCISSOR_TEST);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, source.texture);
        textureParameters(gl.LINEAR);
        gl.useProgram(filterProgram);
        gl.uniform1i(filterProgramSource, 0);
        gl.uniform2f(filterProgramTexel, 1 / width, 1 / height);
        gl.uniform2f(filterProgramOffset, layer.offsetX || 0, layer.offsetY || 0);
        const matrix = layer.matrix;
        gl.uniform1f(filterProgramKind, matrix ? 1 : 0);
        if (matrix) {
            gl.uniform4f(filterProgramRows[0], matrix[0], matrix[1], matrix[2], matrix[3]);
            gl.uniform4f(filterProgramRows[1], matrix[5], matrix[6], matrix[7], matrix[8]);
            gl.uniform4f(filterProgramRows[2], matrix[10], matrix[11], matrix[12], matrix[13]);
            gl.uniform4f(filterProgramRows[3], matrix[15], matrix[16], matrix[17], matrix[18]);
            gl.uniform4f(filterProgramBias, matrix[4], matrix[9], matrix[14], matrix[19]);
        }
        drawFullscreen(filterProgram);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    }
    function renderLayer(layer, usedLayers) {
        const entry = ensureLayerTargets(layer);
        usedLayers.add(layer.id);
        renderInto(layer.child, entry.base, usedLayers);
        if (layer.progressive) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            progressivePass(entry.base, entry.scratch, entry.width, entry.height, layer, false);
            progressivePass(entry.scratch, entry.base, entry.width, entry.height, layer, true);
        } else if (layer.filter === 1 && (layer.sigmaX > 0 || layer.sigmaY > 0)) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            blurPass(entry.base, entry.scratch, entry.width, entry.height, layer.sigmaX, layer.sigmaY, layer.tile);
            blurPass(entry.scratch, entry.base, entry.width, entry.height, layer.sigmaX, layer.sigmaY, layer.tile);
        }
        if (layer.matrix || layer.offsetX || layer.offsetY) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            filterPass(entry.base, entry.scratch, entry.width, entry.height, layer);
            entry.output = entry.scratch;
        } else {
            entry.output = entry.base;
        }
    }
    function bindSceneTexture(batch) {
        gl.activeTexture(gl.TEXTURE0);
        if (batch.layer) {
            const entry = layerCache.get(batch.layer.id);
            if (!entry || !entry.output) return false;
            gl.bindTexture(gl.TEXTURE_2D, entry.output.texture);
        } else {
            gl.bindTexture(gl.TEXTURE_2D, images.get(batch.id));
        }
        textureParameters(batch.linear ? gl.LINEAR : gl.NEAREST);
        return true;
    }
    function bindSceneData(scene) {
        gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
        bindSceneVertices();
        gl.activeTexture(gl.TEXTURE1);
        gl.bindTexture(gl.TEXTURE_2D, records);
        textureParameters(gl.NEAREST);
        gl.activeTexture(gl.TEXTURE0);
    }
    function copyTargetToDestination(source, target, width, height) {
        gl.bindFramebuffer(gl.FRAMEBUFFER, target ? target.framebuffer : null);
        gl.viewport(0, 0, width, height);
        gl.disable(gl.SCISSOR_TEST);
        gl.disable(gl.BLEND);
        gl.bindBuffer(gl.ARRAY_BUFFER, fullscreen);
        gl.enableVertexAttribArray(0);
        gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
        gl.useProgram(copyProgram);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, source.texture);
        textureParameters(gl.NEAREST);
        gl.uniform1i(copyProgramSource, 0);
        gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    }
    function renderIntoBlended(scene, target, usedLayers) {
        for (const layer of scene.layers) renderLayer(layer, usedLayers);
        const work = borrowBlendTargets(scene.width, scene.height);
        let current = work.a;
        let other = work.b;
        gl.bindFramebuffer(gl.FRAMEBUFFER, current.framebuffer);
        gl.viewport(0, 0, scene.width, scene.height);
        gl.disable(gl.SCISSOR_TEST);
        gl.clearColor(0, 0, 0, 0);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
        const count = scene.records.length / 4;
        const width = Math.min(limit, Math.max(1, count)), height = Math.ceil(count / width);
        if (height > limit || gl.isContextLost()) throw Error('WebGL scene records exceed the texture limit');
        if (scene.batches.length) {
            gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
            gl.bufferData(gl.ARRAY_BUFFER, scene.vertices.view, gl.STREAM_DRAW);
            gl.activeTexture(gl.TEXTURE1);
            gl.bindTexture(gl.TEXTURE_2D, records);
            textureParameters(gl.NEAREST);
            let data = scene.records.view;
            if (width * height !== count) {
                if (padding.length < width * height * 4) padding = new Float32Array(width * height * 4);
                padding.set(data); data = padding;
            }
            gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA32F, width, height, 0, gl.RGBA, gl.FLOAT, data);
            gl.activeTexture(gl.TEXTURE0);
            bindSceneData(scene);
        }
        for (const batch of scene.batches) {
            if (batch.backdrop) {
                applyBackdrop(current.framebuffer, scene.width, scene.height, batch.backdrop);
                gl.bindFramebuffer(gl.FRAMEBUFFER, current.framebuffer);
                gl.viewport(0, 0, scene.width, scene.height);
                bindSceneData(scene);
                continue;
            }
            const mode = batch.blend || 0;
            if (mode > 15) {
                gl.bindFramebuffer(gl.FRAMEBUFFER, work.source.framebuffer);
                gl.viewport(0, 0, scene.width, scene.height);
                gl.disable(gl.SCISSOR_TEST);
                gl.clearColor(0, 0, 0, 0);
                gl.clear(gl.COLOR_BUFFER_BIT);
                gl.enable(gl.BLEND);
                gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
                bindSceneData(scene);
                if (!bindSceneTexture(batch)) continue;
                gl.drawArrays(gl.TRIANGLES, batch.first, batch.count);
                gl.bindFramebuffer(gl.FRAMEBUFFER, other.framebuffer);
                gl.viewport(0, 0, scene.width, scene.height);
                gl.disable(gl.BLEND);
                gl.disable(gl.SCISSOR_TEST);
                gl.activeTexture(gl.TEXTURE0);
                gl.bindTexture(gl.TEXTURE_2D, work.source.texture);
                textureParameters(gl.NEAREST);
                gl.activeTexture(gl.TEXTURE1);
                gl.bindTexture(gl.TEXTURE_2D, current.texture);
                textureParameters(gl.NEAREST);
                gl.bindBuffer(gl.ARRAY_BUFFER, fullscreen);
                gl.enableVertexAttribArray(0);
                gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
                gl.useProgram(blendProgram);
                gl.uniform1i(blendProgramSource, 0);
                gl.uniform1i(blendProgramDestination, 1);
                gl.uniform4f(blendProgramParams, mode, 0, 0, 0);
                gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
                gl.enable(gl.BLEND);
                gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
                const previous = current;
                current = other;
                other = previous;
                gl.bindFramebuffer(gl.FRAMEBUFFER, current.framebuffer);
                bindSceneData(scene);
                continue;
            }
            gl.bindFramebuffer(gl.FRAMEBUFFER, current.framebuffer);
            gl.viewport(0, 0, scene.width, scene.height);
            gl.enable(gl.BLEND);
            applyBlend(mode);
            if (!bindSceneTexture(batch)) continue;
            gl.drawArrays(gl.TRIANGLES, batch.first, batch.count);
            gl.activeTexture(gl.TEXTURE1);
            gl.bindTexture(gl.TEXTURE_2D, records);
        }
        copyTargetToDestination(current, target, scene.width, scene.height);
    }
    function renderInto(scene, target, usedLayers) {
        if (scene.batches.some(batch => (batch.blend || 0) > 15)) {
            renderIntoBlended(scene, target, usedLayers);
            return;
        }
        for (const layer of scene.layers) renderLayer(layer, usedLayers);
        gl.bindFramebuffer(gl.FRAMEBUFFER, target ? target.framebuffer : null);
        gl.viewport(0, 0, scene.width, scene.height);
        gl.disable(gl.SCISSOR_TEST);
        gl.clearColor(0, 0, 0, 0);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
        if (!scene.batches.length) return;
        const count = scene.records.length / 4;
        const width = Math.min(limit, Math.max(1, count)), height = Math.ceil(count / width);
        if (height > limit || gl.isContextLost()) throw Error('WebGL scene records exceed the texture limit');
        gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
        gl.bufferData(gl.ARRAY_BUFFER, scene.vertices.view, gl.STREAM_DRAW);
        bindSceneVertices();
        gl.activeTexture(gl.TEXTURE1);
        gl.bindTexture(gl.TEXTURE_2D, records);
        textureParameters(gl.NEAREST);
        let data = scene.records.view;
        if (width * height !== count) {
            if (padding.length < width * height * 4) padding = new Float32Array(width * height * 4);
            padding.set(data); data = padding;
        }
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA32F, width, height, 0, gl.RGBA, gl.FLOAT, data);
        gl.activeTexture(gl.TEXTURE0);
        for (const batch of scene.batches) {
            if (batch.backdrop) {
                applyBackdrop(target ? target.framebuffer : null, scene.width, scene.height, batch.backdrop);
                gl.bindBuffer(gl.ARRAY_BUFFER, vertices);
                bindSceneVertices();
                gl.activeTexture(gl.TEXTURE1);
                gl.bindTexture(gl.TEXTURE_2D, records); textureParameters(gl.NEAREST);
                gl.activeTexture(gl.TEXTURE0);
                continue;
            }
            applyBlend(batch.blend || 0);
            gl.activeTexture(gl.TEXTURE0);
            if (batch.layer) {
                const entry = layerCache.get(batch.layer.id);
                if (!entry || !entry.output) continue;
                gl.bindTexture(gl.TEXTURE_2D, entry.output.texture);
            } else {
                gl.bindTexture(gl.TEXTURE_2D, images.get(batch.id));
            }
            textureParameters(batch.linear ? gl.LINEAR : gl.NEAREST);
            gl.drawArrays(gl.TRIANGLES, batch.first, batch.count);
            // A non-fixed batch is isolated in renderIntoBlended; fixed batches leave
            // texture unit 0 bound for the next batch.
            gl.activeTexture(gl.TEXTURE0);
        }
    }
    return {
        canvas, limit, name: 'webgl2', close, upload, uploadExternal,
        release(id) { gl.deleteTexture(images.get(id)); images.delete(id); },
        render(scene) {
            if (gl.isContextLost()) return false;
            if (gl.drawingBufferWidth !== scene.width || gl.drawingBufferHeight !== scene.height) return false;
            const usedLayers = new Set();
            usedBlendTargets = new Set();
            try {
                renderInto(scene, null, usedLayers);
            } finally {
                for (const [id, entry] of layerCache) {
                    if (!usedLayers.has(id)) { deleteLayerTargets(entry); layerCache.delete(id); }
                }
                for (const [key, entry] of blendTargets) {
                    if (!usedBlendTargets.has(key)) { deleteBlendTargets(entry); blendTargets.delete(key); }
                }
            }
            const error = gl.getError();
            if (error === gl.CONTEXT_LOST_WEBGL) return false;
            if (error !== gl.NO_ERROR) throw Error('WebGL submission failed with error ' + error);
            return true;
        },
    };
}
