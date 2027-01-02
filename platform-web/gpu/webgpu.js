// Copyright (c) 2026 Enaium. MIT license.

function openGpu(canvas) {
    return navigator.gpu.requestAdapter().then(adapter => adapter && adapter.requestDevice())
        .then(device => device && createGpuRenderer(canvas, device));
}

function createGpuRenderer(canvas, device) {
    const context = canvas.getContext('webgpu');
    if (!context) { device.destroy(); return null; }
    const format = navigator.gpu.getPreferredCanvasFormat();
    try {
        const module = device.createShaderModule({code: shader});
        function attribute(i) {
            return {shaderLocation: i, offset: i * 8, format: i === 4 ? 'float32' : 'float32x2'};
        }
        const recordLayout = device.createBindGroupLayout({entries: [{
            binding: 0, visibility: GPUShaderStage.FRAGMENT, buffer: {type: 'read-only-storage'},
        }]});
        const textureLayout = device.createBindGroupLayout({entries: [
            {binding: 0, visibility: GPUShaderStage.FRAGMENT, texture: {sampleType: 'float'}},
            {binding: 1, visibility: GPUShaderStage.FRAGMENT, sampler: {type: 'filtering'}},
        ]});
        const sceneLayout = device.createPipelineLayout({bindGroupLayouts: [recordLayout, textureLayout]});
        function blendFactors(mode) {
            const swaps = {
                0: ['one', 'one-minus-src-alpha', 'one', 'one-minus-src-alpha'],
                1: ['zero', 'zero', 'zero', 'zero'],
                2: ['one', 'zero', 'one', 'zero'],
                3: ['zero', 'one', 'zero', 'one'],
                4: ['one-minus-dst-alpha', 'one', 'one-minus-dst-alpha', 'one'],
                5: ['dst-alpha', 'zero', 'dst-alpha', 'zero'],
                6: ['zero', 'src-alpha', 'zero', 'src-alpha'],
                7: ['one-minus-dst-alpha', 'zero', 'one-minus-dst-alpha', 'zero'],
                8: ['zero', 'one-minus-src-alpha', 'zero', 'one-minus-src-alpha'],
                9: ['dst-alpha', 'one-minus-src-alpha', 'dst-alpha', 'one-minus-src-alpha'],
                10: ['one-minus-dst-alpha', 'src-alpha', 'one-minus-dst-alpha', 'src-alpha'],
                11: ['one-minus-dst-alpha', 'one-minus-src-alpha', 'one-minus-dst-alpha', 'one-minus-src-alpha'],
                12: ['one', 'one', 'one', 'one'],
                13: ['dst', 'zero', 'dst-alpha', 'zero'],
                14: ['dst', 'one-minus-src-alpha', 'dst-alpha', 'one-minus-src-alpha'],
                15: ['one', 'one-minus-src', 'one', 'one-minus-src-alpha'],
            };
            return swaps[mode] || swaps[0];
        }
        const pipelines = new Map();
        function scenePipeline(mode) {
            let pipeline = pipelines.get(mode);
            if (pipeline) return pipeline;
            const factors = blendFactors(mode);
            const blend = {
                color: {srcFactor: factors[0], dstFactor: factors[1], operation: 'add'},
                alpha: {srcFactor: factors[2], dstFactor: factors[3], operation: 'add'},
            };
            pipeline = device.createRenderPipeline({
                layout: sceneLayout, primitive: {topology: 'triangle-list'},
                vertex: {module, entryPoint: 'vs', buffers: [{arrayStride: 36, attributes: [0, 1, 2, 3, 4].map(attribute)}]},
                fragment: {module, entryPoint: 'fs', targets: [{format, blend}]},
            });
            pipelines.set(mode, pipeline);
            return pipeline;
        }
        context.configure({device, format, alphaMode: 'premultiplied'});
        return gpuScene(canvas, device, context,
            {format, pipeline: scenePipeline, recordLayout, textureLayout}, format);
    } catch (error) { device.destroy(); throw error; }
}

function gpuScene(canvas, device, context, sceneApi, format) {
    const images = new Map();
    const layerTargets = new Map();
    const bufferPool = [];
    let frameBuffers = [];
    const backdropModule = device.createShaderModule({code: backdropShader});
    const backdropSampler = device.createSampler({magFilter: 'linear', minFilter: 'linear'});
    const blurSamplers = [
        device.createSampler({magFilter: 'linear', minFilter: 'linear', addressModeU: 'clamp-to-edge', addressModeV: 'clamp-to-edge'}),
        device.createSampler({magFilter: 'linear', minFilter: 'linear', addressModeU: 'repeat', addressModeV: 'repeat'}),
        device.createSampler({magFilter: 'linear', minFilter: 'linear', addressModeU: 'mirror-repeat', addressModeV: 'mirror-repeat'}),
    ];
    const samplers = ['nearest', 'linear'].map(filter => device.createSampler({magFilter: filter, minFilter: filter}));
    const blurPipeline = device.createRenderPipeline({
        layout: 'auto', primitive: {topology: 'triangle-strip'},
        vertex: {module: backdropModule, entryPoint: 'vs'},
        fragment: {module: backdropModule, entryPoint: 'blur', targets: [{format}]},
    });
    const copyPipeline = device.createRenderPipeline({
        layout: 'auto', primitive: {topology: 'triangle-strip'},
        vertex: {module: backdropModule, entryPoint: 'vs'},
        fragment: {module: backdropModule, entryPoint: 'copy', targets: [{format}]},
    });
    const filterModule = device.createShaderModule({code: filterShader});
    const filterPipeline = device.createRenderPipeline({
        layout: 'auto', primitive: {topology: 'triangle-strip'},
        vertex: {module: filterModule, entryPoint: 'vs'},
        fragment: {module: filterModule, entryPoint: 'fs', targets: [{format}]},
    });
    const progressiveModule = device.createShaderModule({code: progressiveShader});
    const progressivePipeline = device.createRenderPipeline({
        layout: 'auto', primitive: {topology: 'triangle-strip'},
        vertex: {module: progressiveModule, entryPoint: 'vs'},
        fragment: {module: progressiveModule, entryPoint: 'fs', targets: [{format}]},
    });
    const blendModule = device.createShaderModule({code: blendShader});
    const blendPipeline = device.createRenderPipeline({
        layout: 'auto', primitive: {topology: 'triangle-strip'},
        vertex: {module: blendModule, entryPoint: 'vs'},
        fragment: {module: blendModule, entryPoint: 'fs', targets: [{format}]},
    });
    const backdropParamsStride = 256;
    let backdropParams = null;
    let backdropParamCapacity = 0;
    let paramCursor = 0;
    const retiredBackdropParams = [];
    function ensureBackdropParams(count) {
        if (backdropParamCapacity >= count) return;
        const capacity = Math.max(16, count);
        const next = device.createBuffer({size: capacity * backdropParamsStride,
            usage: GPUBufferUsage.UNIFORM | GPUBufferUsage.COPY_DST});
        if (backdropParams) retiredBackdropParams.push(backdropParams);
        backdropParams = next; backdropParamCapacity = capacity;
    }
    function backdropParamsGroup(width, height, radiusX, radiusY) {
        const index = paramCursor++;
        ensureBackdropParams(index + 1);
        device.queue.writeBuffer(backdropParams, index * backdropParamsStride,
            new Float32Array([1 / width, 1 / height, radiusX, radiusY]));
        return device.createBindGroup({
            layout: blurPipeline.getBindGroupLayout(1),
            entries: [{binding: 0, resource: {
                buffer: backdropParams, offset: index * backdropParamsStride, size: 16,
            }}],
        });
    }
    function textureGroup(view, layout, sampler = backdropSampler) {
        return device.createBindGroup({layout, entries: [
            {binding: 0, resource: view}, {binding: 1, resource: sampler},
        ]});
    }
    const backdropTargets = new Map();
    let usedBackdrops = new Set();
    function deleteBackdropTargets(entry) {
        for (const texture of [entry.sceneTexture, entry.captureTexture, entry.blurTextureA, entry.blurTextureB]) {
            if (texture) texture.destroy();
        }
    }
    function ensureBackdropTargets(width, height) {
        const w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        if (w > device.limits.maxTextureDimension2D || h > device.limits.maxTextureDimension2D) {
            throw Error('WebGPU backdrop target exceeds texture limits');
        }
        const key = w + 'x' + h;
        usedBackdrops.add(key);
        let entry = backdropTargets.get(key);
        if (entry) return entry;
        const sceneTexture = device.createTexture({size: [w, h], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_SRC});
        const captureTexture = device.createTexture({size: [w, h], format,
            usage: GPUTextureUsage.COPY_DST | GPUTextureUsage.TEXTURE_BINDING});
        const blurTextureA = device.createTexture({size: [w, h], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING});
        const blurTextureB = device.createTexture({size: [w, h], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING});
        const sceneView = sceneTexture.createView();
        const captureView = captureTexture.createView();
        const blurViewA = blurTextureA.createView();
        const blurViewB = blurTextureB.createView();
        entry = {
            sceneTexture, captureTexture, blurTextureA, blurTextureB,
            sceneView, captureView, blurViewA, blurViewB,
            sceneGroup: textureGroup(sceneView, copyPipeline.getBindGroupLayout(0)),
            captureGroups: blurSamplers.map(sampler =>
                textureGroup(captureView, blurPipeline.getBindGroupLayout(0), sampler)),
            blurGroupsA: blurSamplers.map(sampler =>
                textureGroup(blurViewA, blurPipeline.getBindGroupLayout(0), sampler)),
            blurGroupsB: blurSamplers.map(sampler =>
                textureGroup(blurViewB, copyPipeline.getBindGroupLayout(0), sampler)),
        };
        backdropTargets.set(key, entry);
        return entry;
    }
    function applyBackdrop(encoder, width, height, backdrop, paramsGroup, targets,
        targetTexture = targets.sceneTexture, targetView = targets.sceneView) {
        const x = Math.max(0, Math.floor(backdrop.x));
        const y = Math.max(0, Math.floor(backdrop.y));
        const right = Math.min(width, Math.ceil(backdrop.x + backdrop.width));
        const bottom = Math.min(height, Math.ceil(backdrop.y + backdrop.height));
        if (right <= x || bottom <= y) return;
        const samplerIndex = backdrop.tile === 1 ? 1 : backdrop.tile === 2 ? 2 : 0;
        const w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        encoder.copyTextureToTexture({texture: targetTexture}, {texture: targets.captureTexture}, [w, h]);
        let pass = encoder.beginRenderPass({colorAttachments: [{
            view: targets.blurViewA, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(blurPipeline); pass.setBindGroup(0, targets.captureGroups[samplerIndex]); pass.setBindGroup(1, paramsGroup);
        pass.draw(4); pass.end();
        // A second pass improves the radius without changing the public API.
        pass = encoder.beginRenderPass({colorAttachments: [{
            view: targets.blurViewB, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(blurPipeline); pass.setBindGroup(0, targets.blurGroupsA[samplerIndex]); pass.setBindGroup(1, paramsGroup);
        pass.draw(4); pass.end();
        pass = encoder.beginRenderPass({colorAttachments: [{
            view: targetView, loadOp: 'load', storeOp: 'store',
        }]});
        pass.setPipeline(copyPipeline); pass.setBindGroup(0, targets.blurGroupsB[samplerIndex]);
        pass.setScissorRect(x, y, right - x, bottom - y);
        pass.draw(4); pass.end();
    }
    const blendTargets = new Map();
    let usedBlendTargets = new Set();
    function deleteBlendTargets(entry) {
        for (const target of [entry.source, entry.a, entry.b]) target.texture.destroy();
    }
    function borrowBlendTargets(width, height) {
        const w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        const key = w + 'x' + h;
        usedBlendTargets.add(key);
        let entry = blendTargets.get(key);
        if (!entry) {
            entry = {
                width: w, height: h,
                source: createRenderTarget(w, h),
                a: createRenderTarget(w, h),
                b: createRenderTarget(w, h),
            };
            blendTargets.set(key, entry);
        }
        return entry;
    }
    function blendModeGroup(mode) {
        const index = paramCursor++;
        ensureBackdropParams(index + 1);
        device.queue.writeBuffer(backdropParams, index * backdropParamsStride,
            new Float32Array([mode, 0, 0, 0]));
        return device.createBindGroup({
            layout: blendPipeline.getBindGroupLayout(1),
            entries: [{binding: 0, resource: {
                buffer: backdropParams, offset: index * backdropParamsStride, size: 16,
            }}],
        });
    }
    function blendTextureGroup(sourceView, destinationView) {
        return device.createBindGroup({
            layout: blendPipeline.getBindGroupLayout(0),
            entries: [
                {binding: 0, resource: sourceView},
                {binding: 1, resource: destinationView},
                {binding: 2, resource: backdropSampler},
            ],
        });
    }
    function deleteLayerTargets(entry) {
        if (entry.base) entry.base.texture.destroy();
        if (entry.scratch) entry.scratch.texture.destroy();
        entry.base = entry.scratch = entry.output = null;
    }
    function createRenderTarget(width, height) {
        const texture = device.createTexture({size: [width, height], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_SRC});
        const view = texture.createView();
        const mainGroups = samplers.map(sampler => device.createBindGroup({layout: sceneApi.textureLayout, entries: [
            {binding: 0, resource: view}, {binding: 1, resource: sampler},
        ]}));
        const blurGroups = blurSamplers.map(sampler => device.createBindGroup({layout: blurPipeline.getBindGroupLayout(0), entries: [
            {binding: 0, resource: view}, {binding: 1, resource: sampler},
        ]}));
        return {texture, view, width, height, mainGroups, blurGroups};
    }
    function ensureLayerTargets(layer) {
        const width = Math.max(1, Math.round(layer.width)), height = Math.max(1, Math.round(layer.height));
        let entry = layerTargets.get(layer.id);
        if (entry && (entry.width !== width || entry.height !== height)) {
            deleteLayerTargets(entry); entry = null;
        }
        if (!entry) {
            entry = {width, height, base: createRenderTarget(width, height), scratch: null, output: null};
            layerTargets.set(layer.id, entry);
        }
        return entry;
    }
    function acquireSceneBuffers(scene) {
        const v = scene.vertices.view, r = scene.records.view;
        if (v.byteLength > device.limits.maxBufferSize || r.byteLength > device.limits.maxStorageBufferBindingSize) return null;
        const buffers = bufferPool.pop() || {vertices: null, records: null, recordGroup: null};
        if (!buffers.vertices || buffers.vertices.size < v.byteLength) {
            if (buffers.vertices) buffers.vertices.destroy();
            buffers.vertices = device.createBuffer({size: v.byteLength, usage: GPUBufferUsage.VERTEX | GPUBufferUsage.COPY_DST});
        }
        if (!buffers.records || buffers.records.size < r.byteLength) {
            if (buffers.records) buffers.records.destroy();
            buffers.records = device.createBuffer({size: r.byteLength, usage: GPUBufferUsage.STORAGE | GPUBufferUsage.COPY_DST});
            buffers.recordGroup = device.createBindGroup({layout: sceneApi.recordLayout, entries: [{binding: 0, resource: {buffer: buffers.records}}]});
        }
        device.queue.writeBuffer(buffers.vertices, 0, v);
        device.queue.writeBuffer(buffers.records, 0, r);
        return buffers;
    }
    function close() {
        context.unconfigure();
        for (const image of images.values()) image.texture.destroy();
        images.clear();
        for (const entry of layerTargets.values()) deleteLayerTargets(entry);
        layerTargets.clear();
        for (const buffers of bufferPool.concat(frameBuffers)) {
            if (buffers.vertices) buffers.vertices.destroy();
            if (buffers.records) buffers.records.destroy();
        }
        bufferPool.length = 0;
        frameBuffers = [];
        for (const entry of backdropTargets.values()) deleteBackdropTargets(entry);
        backdropTargets.clear();
        for (const entry of blendTargets.values()) deleteBlendTargets(entry);
        blendTargets.clear();
        if (backdropParams) backdropParams.destroy();
        for (const buffer of retiredBackdropParams) buffer.destroy();
        device.destroy();
    }
    function release(id) {
        const image = images.get(id);
        if (image) image.texture.destroy();
        images.delete(id);
    }
    function upload(id, width, height, rgba) {
        let image = images.get(id);
        if (!image || image.texture.width !== width || image.texture.height !== height) {
            release(id);
            const texture = device.createTexture({size: [width, height], format: 'rgba8unorm', usage: GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST});
            const view = texture.createView();
            const groups = samplers.map(sampler => device.createBindGroup({layout: sceneApi.textureLayout, entries: [
                {binding: 0, resource: view}, {binding: 1, resource: sampler},
            ]}));
            image = {texture, groups}; images.set(id, image);
        }
        device.queue.writeTexture({texture: image.texture}, rgba, {bytesPerRow: width * 4}, [width, height]);
    }
    function uploadExternal(id, width, height, source) {
        try {
            let image = images.get(id);
            if (!image || image.texture.width !== width || image.texture.height !== height) {
                release(id);
                const texture = device.createTexture({
                    size: [width, height], format: 'rgba8unorm',
                    usage: GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST | GPUTextureUsage.RENDER_ATTACHMENT,
                });
                const view = texture.createView();
                const groups = samplers.map(sampler => device.createBindGroup({layout: sceneApi.textureLayout, entries: [
                    {binding: 0, resource: view}, {binding: 1, resource: sampler},
                ]}));
                image = {texture, groups}; images.set(id, image);
            }
            device.queue.copyExternalImageToTexture({source}, {texture: image.texture}, [width, height]);
            return true;
        } catch (error) {
            return false;
        }
    }
    function blurPass(encoder, source, destination, width, height, radiusX, radiusY, tile) {
        const samplerIndex = tile === 1 ? 1 : tile === 2 ? 2 : 0;
        const paramsGroup = backdropParamsGroup(width, height, radiusX, radiusY);
        const pass = encoder.beginRenderPass({colorAttachments: [{
            view: destination.view, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(blurPipeline);
        pass.setBindGroup(0, source.blurGroups[samplerIndex]);
        pass.setBindGroup(1, paramsGroup);
        pass.draw(4);
        pass.end();
    }
    function progressiveParamsGroup(width, height, progressive, grainPass) {
        const index = paramCursor++;
        ensureBackdropParams(index + 1);
        const data = new Float32Array(44);
        data[0] = width; data[1] = height;
        data[2] = progressive.startX; data[3] = progressive.startY;
        data[4] = progressive.endX; data[5] = progressive.endY;
        data[6] = progressive.falloff;
        data[7] = progressive.grain;
        data[8] = progressive.maxRadius;
        data[9] = progressive.kind;
        data[10] = progressive.stopCount;
        data[11] = grainPass ? 1 : 0;
        data.set(progressive.stops, 12);
        device.queue.writeBuffer(backdropParams, index * backdropParamsStride, data);
        return device.createBindGroup({
            layout: progressivePipeline.getBindGroupLayout(1),
            entries: [{binding: 0, resource: {
                buffer: backdropParams, offset: index * backdropParamsStride, size: 176,
            }}],
        });
    }
    function progressivePass(encoder, sourceView, destinationTexture, width, height, layer, grainPass) {
        const samplerIndex = layer.tile === 1 ? 1 : layer.tile === 2 ? 2 : 0;
        const sourceGroup = device.createBindGroup({
            layout: progressivePipeline.getBindGroupLayout(0),
            entries: [
                {binding: 0, resource: sourceView},
                {binding: 1, resource: blurSamplers[samplerIndex]},
            ],
        });
        const pass = encoder.beginRenderPass({colorAttachments: [{
            view: destinationTexture.createView(),
            clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(progressivePipeline);
        pass.setBindGroup(0, sourceGroup);
        pass.setBindGroup(1, progressiveParamsGroup(width, height, layer.progressive, grainPass));
        pass.draw(4);
        pass.end();
    }
    function filterParamsGroup(width, height, layer) {
        const index = paramCursor++;
        ensureBackdropParams(index + 1);
        const data = new Float32Array(28);
        data[0] = layer.offsetX || 0;
        data[1] = layer.offsetY || 0;
        data[2] = width;
        data[3] = height;
        const matrix = layer.matrix;
        data[4] = matrix ? 1 : 0;
        if (matrix) {
            data[8] = matrix[0]; data[9] = matrix[1]; data[10] = matrix[2]; data[11] = matrix[3];
            data[12] = matrix[5]; data[13] = matrix[6]; data[14] = matrix[7]; data[15] = matrix[8];
            data[16] = matrix[10]; data[17] = matrix[11]; data[18] = matrix[12]; data[19] = matrix[13];
            data[20] = matrix[15]; data[21] = matrix[16]; data[22] = matrix[17]; data[23] = matrix[18];
            data[24] = matrix[4]; data[25] = matrix[9]; data[26] = matrix[14]; data[27] = matrix[19];
        }
        device.queue.writeBuffer(backdropParams, index * backdropParamsStride, data);
        return device.createBindGroup({
            layout: filterPipeline.getBindGroupLayout(1),
            entries: [{binding: 0, resource: {buffer: backdropParams, offset: index * backdropParamsStride, size: 112}}],
        });
    }
    function filterPass(encoder, source, destination, width, height, layer) {
        const sourceGroup = device.createBindGroup({
            layout: filterPipeline.getBindGroupLayout(0),
            entries: [
                {binding: 0, resource: source.view},
                {binding: 1, resource: backdropSampler},
            ],
        });
        const pass = encoder.beginRenderPass({colorAttachments: [{
            view: destination.view, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(filterPipeline);
        pass.setBindGroup(0, sourceGroup);
        pass.setBindGroup(1, filterParamsGroup(width, height, layer));
        pass.draw(4);
        pass.end();
    }
    function renderLayer(encoder, layer, usedLayers) {
        const entry = ensureLayerTargets(layer);
        usedLayers.add(layer.id);
        renderScene(encoder, layer.child, entry.base.view, usedLayers);
        if (layer.progressive) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            progressivePass(encoder, entry.base.view, entry.scratch.texture, entry.width, entry.height, layer, false);
            progressivePass(encoder, entry.scratch.view, entry.base.texture, entry.width, entry.height, layer, true);
        } else if (layer.filter === 1 && (layer.sigmaX > 0 || layer.sigmaY > 0)) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            blurPass(encoder, entry.base, entry.scratch, entry.width, entry.height, layer.sigmaX, layer.sigmaY, layer.tile);
            blurPass(encoder, entry.scratch, entry.base, entry.width, entry.height, layer.sigmaX, layer.sigmaY, layer.tile);
        }
        if (layer.matrix || layer.offsetX || layer.offsetY) {
            if (!entry.scratch) entry.scratch = createRenderTarget(entry.width, entry.height);
            filterPass(encoder, entry.base, entry.scratch, entry.width, entry.height, layer);
            entry.output = entry.scratch;
        } else {
            entry.output = entry.base;
        }
    }
    function renderScene(encoder, scene, targetView, usedLayers) {
        for (const layer of scene.layers) renderLayer(encoder, layer, usedLayers);
        let buffers = null;
        if (scene.batches.length) {
            buffers = acquireSceneBuffers(scene);
            if (!buffers) throw Error('WebGPU scene exceeds buffer limits');
            frameBuffers.push(buffers);
        }
        const drawBatch = (pass, batch, pipelineMode = batch.blend || 0) => {
            pass.setPipeline(sceneApi.pipeline(pipelineMode));
            if (!buffers) return;
            pass.setVertexBuffer(0, buffers.vertices);
            pass.setBindGroup(0, buffers.recordGroup);
            if (batch.layer) {
                const entry = layerTargets.get(batch.layer.id);
                pass.setBindGroup(1, entry.output.mainGroups[batch.linear ? 1 : 0]);
            } else {
                pass.setBindGroup(1, images.get(batch.id).groups[Number(batch.linear)]);
            }
            pass.draw(batch.count, 1, batch.first);
        };
        const hasBackdrop = scene.batches.some(batch => batch.backdrop);
        const hasNonFixed = scene.batches.some(batch => (batch.blend || 0) > 15);
        if (!hasBackdrop && !hasNonFixed) {
            const pass = encoder.beginRenderPass({colorAttachments: [{
                view: targetView,
                clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            if (buffers) for (const batch of scene.batches) drawBatch(pass, batch);
            pass.end();
            return;
        }
        if (hasNonFixed) {
            const work = borrowBlendTargets(scene.width, scene.height);
            let current = work.a;
            let other = work.b;
            let pass = encoder.beginRenderPass({colorAttachments: [{
                view: current.view,
                clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            let backdrop = null;
            for (const batch of scene.batches) {
                if (batch.backdrop) {
                    if (!backdrop) backdrop = ensureBackdropTargets(scene.width, scene.height);
                    const paramsGroup = backdropParamsGroup(scene.width, scene.height,
                        Math.max(0.5, batch.backdrop.sigmaX), Math.max(0.5, batch.backdrop.sigmaY));
                    pass.end();
                    applyBackdrop(encoder, scene.width, scene.height, batch.backdrop, paramsGroup,
                        backdrop, current.texture, current.view);
                    pass = encoder.beginRenderPass({colorAttachments: [{
                        view: current.view, loadOp: 'load', storeOp: 'store',
                    }]});
                    continue;
                }
                const mode = batch.blend || 0;
                if (mode > 15) {
                    pass.end();
                    const sourcePass = encoder.beginRenderPass({colorAttachments: [{
                        view: work.source.view,
                        clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
                    }]});
                    drawBatch(sourcePass, batch, 0);
                    sourcePass.end();
                    const blendPass = encoder.beginRenderPass({colorAttachments: [{
                        view: other.view,
                        clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
                    }]});
                    blendPass.setPipeline(blendPipeline);
                    blendPass.setBindGroup(0, blendTextureGroup(work.source.view, current.view));
                    blendPass.setBindGroup(1, blendModeGroup(mode));
                    blendPass.draw(4);
                    blendPass.end();
                    const previous = current;
                    current = other;
                    other = previous;
                    pass = encoder.beginRenderPass({colorAttachments: [{
                        view: current.view, loadOp: 'load', storeOp: 'store',
                    }]});
                    continue;
                }
                drawBatch(pass, batch, mode);
            }
            pass.end();
            const finalPass = encoder.beginRenderPass({colorAttachments: [{
                view: targetView,
                clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            finalPass.setPipeline(copyPipeline);
            finalPass.setBindGroup(0, textureGroup(current.view, copyPipeline.getBindGroupLayout(0)));
            finalPass.draw(4);
            finalPass.end();
            return;
        }
        const targets = ensureBackdropTargets(scene.width, scene.height);
        let pass = encoder.beginRenderPass({colorAttachments: [{
            view: targets.sceneView,
            clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        for (const batch of scene.batches) {
            if (batch.backdrop) {
                const paramsGroup = backdropParamsGroup(scene.width, scene.height,
                    Math.max(0.5, batch.backdrop.sigmaX), Math.max(0.5, batch.backdrop.sigmaY));
                pass.end();
                applyBackdrop(encoder, scene.width, scene.height, batch.backdrop, paramsGroup, targets);
                pass = encoder.beginRenderPass({colorAttachments: [{
                    view: targets.sceneView, loadOp: 'load', storeOp: 'store',
                }]});
                continue;
            }
            drawBatch(pass, batch);
        }
        pass.end();
        const finalPass = encoder.beginRenderPass({colorAttachments: [{
            view: targetView,
            clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        finalPass.setPipeline(copyPipeline);
        finalPass.setBindGroup(0, targets.sceneGroup);
        finalPass.draw(4);
        finalPass.end();
    }
    upload(0, 1, 1, new Uint8Array([255, 255, 255, 255]));
    return {
        canvas, device, limit: device.limits.maxTextureDimension2D, name: 'webgpu', close, upload, uploadExternal, release,
        render(scene) {
            const v = scene.vertices.view, r = scene.records.view;
            if (v.byteLength > device.limits.maxBufferSize || r.byteLength > device.limits.maxStorageBufferBindingSize) return false;
            if (scene.width > device.limits.maxTextureDimension2D || scene.height > device.limits.maxTextureDimension2D) return false;
            paramCursor = 0;
            frameBuffers = [];
            const usedLayers = new Set();
            usedBackdrops = new Set();
            usedBlendTargets = new Set();
            const encoder = device.createCommandEncoder();
            try {
                renderScene(encoder, scene, context.getCurrentTexture().createView(), usedLayers);
                device.queue.submit([encoder.finish()]);
            } finally {
                for (const buffers of frameBuffers) bufferPool.push(buffers);
                frameBuffers = [];
                for (const [id, entry] of layerTargets) {
                    if (!usedLayers.has(id)) { deleteLayerTargets(entry); layerTargets.delete(id); }
                }
                for (const [key, entry] of backdropTargets) {
                    if (!usedBackdrops.has(key)) { deleteBackdropTargets(entry); backdropTargets.delete(key); }
                }
                for (const [key, entry] of blendTargets) {
                    if (!usedBlendTargets.has(key)) { deleteBlendTargets(entry); blendTargets.delete(key); }
                }
            }
            return true;
        },
    };
}
