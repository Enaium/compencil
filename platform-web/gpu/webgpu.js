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
        const blend = {srcFactor: 'one', dstFactor: 'one-minus-src-alpha', operation: 'add'};
        function attribute(i) {
            return {shaderLocation: i, offset: i * 8, format: i === 4 ? 'float32' : 'float32x2'};
        }
        const ready = device.createRenderPipelineAsync({
            layout: 'auto', primitive: {topology: 'triangle-list'},
            vertex: {module, entryPoint: 'vs', buffers: [{arrayStride: 36, attributes: [0, 1, 2, 3, 4].map(attribute)}]},
            fragment: {module, entryPoint: 'fs', targets: [{format, blend: {color: blend, alpha: blend}}]},
        });
        return ready.then(pipeline => {
            context.configure({device, format, alphaMode: 'premultiplied'});
            return gpuScene(canvas, device, context, pipeline, format);
        }).catch(error => { context.unconfigure(); device.destroy(); throw error; });
    } catch (error) { device.destroy(); throw error; }
}

function gpuScene(canvas, device, context, pipeline, format) {
    const images = new Map();
    let vertices, records, recordGroup;
    const backdropModule = device.createShaderModule({code: backdropShader});
    const backdropSampler = device.createSampler({magFilter: 'linear', minFilter: 'linear'});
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
    const backdropParamsStride = 256;
    let backdropParams = null;
    let backdropParamCapacity = 0;
    const retiredBackdropParams = [];
    function ensureBackdropParams(count) {
        if (backdropParamCapacity >= count) return;
        const capacity = Math.max(16, count);
        const next = device.createBuffer({size: capacity * backdropParamsStride,
            usage: GPUBufferUsage.UNIFORM | GPUBufferUsage.COPY_DST});
        if (backdropParams) retiredBackdropParams.push(backdropParams);
        backdropParams = next; backdropParamCapacity = capacity;
    }
    function backdropParamsGroup(width, height, sigma, index) {
        ensureBackdropParams(index + 1);
        device.queue.writeBuffer(backdropParams, index * backdropParamsStride,
            new Float32Array([1 / width, 1 / height, Math.max(0.5, sigma), 0]));
        return device.createBindGroup({
            layout: blurPipeline.getBindGroupLayout(1),
            entries: [{binding: 0, resource: {
                buffer: backdropParams, offset: index * backdropParamsStride, size: 16,
            }}],
        });
    }
    let sceneTexture, sceneView, sceneGroup, captureTexture, captureView, captureGroup;
    let blurTextureA, blurViewA, blurGroupA, blurTextureB, blurViewB, blurGroupB;
    let backdropWidth = 0, backdropHeight = 0;
    function textureGroup(view, layout) {
        return device.createBindGroup({layout, entries: [
            {binding: 0, resource: view}, {binding: 1, resource: backdropSampler},
        ]});
    }
    function deleteBackdropTargets() {
        for (const texture of [sceneTexture, captureTexture, blurTextureA, blurTextureB]) if (texture) texture.destroy();
        sceneTexture = captureTexture = blurTextureA = blurTextureB = null;
        sceneView = captureView = blurViewA = blurViewB = null;
        sceneGroup = captureGroup = blurGroupA = blurGroupB = null;
        backdropWidth = backdropHeight = 0;
    }
    function ensureBackdropTargets(width, height) {
        if (sceneTexture && backdropWidth === width && backdropHeight === height) return;
        deleteBackdropTargets();
        sceneTexture = device.createTexture({size: [width, height], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_SRC});
        captureTexture = device.createTexture({size: [width, height], format,
            usage: GPUTextureUsage.COPY_DST | GPUTextureUsage.TEXTURE_BINDING});
        blurTextureA = device.createTexture({size: [width, height], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING});
        blurTextureB = device.createTexture({size: [width, height], format,
            usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING});
        sceneView = sceneTexture.createView(); captureView = captureTexture.createView();
        blurViewA = blurTextureA.createView(); blurViewB = blurTextureB.createView();
        sceneGroup = textureGroup(sceneView, copyPipeline.getBindGroupLayout(0));
        captureGroup = textureGroup(captureView, blurPipeline.getBindGroupLayout(0));
        blurGroupA = textureGroup(blurViewA, blurPipeline.getBindGroupLayout(0));
        blurGroupB = textureGroup(blurViewB, copyPipeline.getBindGroupLayout(0));
        backdropWidth = width; backdropHeight = height;
    }
    function applyBackdrop(encoder, width, height, backdrop, paramsGroup) {
        const x = Math.max(0, Math.floor(backdrop.x));
        const y = Math.max(0, Math.floor(backdrop.y));
        const right = Math.min(width, Math.ceil(backdrop.x + backdrop.width));
        const bottom = Math.min(height, Math.ceil(backdrop.y + backdrop.height));
        if (right <= x || bottom <= y) return;
        encoder.copyTextureToTexture({texture: sceneTexture}, {texture: captureTexture}, [width, height]);
        let pass = encoder.beginRenderPass({colorAttachments: [{
            view: blurViewA, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(blurPipeline); pass.setBindGroup(0, captureGroup); pass.setBindGroup(1, paramsGroup);
        pass.draw(4); pass.end();
        // A second pass improves the radius without changing the public API.
        pass = encoder.beginRenderPass({colorAttachments: [{
            view: blurViewB, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
        }]});
        pass.setPipeline(blurPipeline); pass.setBindGroup(0, blurGroupA); pass.setBindGroup(1, paramsGroup);
        pass.draw(4); pass.end();
        pass = encoder.beginRenderPass({colorAttachments: [{
            view: sceneView, loadOp: 'load', storeOp: 'store',
        }]});
        pass.setPipeline(copyPipeline); pass.setBindGroup(0, blurGroupB);
        pass.setScissorRect(x, y, right - x, bottom - y);
        pass.draw(4); pass.end();
    }
    function close() {
        context.unconfigure();
        for (const image of images.values()) image.texture.destroy();
        images.clear();
        if (vertices) vertices.destroy();
        if (records) records.destroy();
        deleteBackdropTargets();
        if (backdropParams) backdropParams.destroy();
        for (const buffer of retiredBackdropParams) buffer.destroy();
        device.destroy();
    }
    function release(id) {
        const image = images.get(id);
        if (image) image.texture.destroy();
        images.delete(id);
    }
    const samplers = ['nearest', 'linear'].map(filter => device.createSampler({magFilter: filter, minFilter: filter}));
    function upload(id, width, height, rgba) {
        let image = images.get(id);
        if (!image || image.texture.width !== width || image.texture.height !== height) {
            release(id);
            const texture = device.createTexture({size: [width, height], format: 'rgba8unorm', usage: GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST});
            const view = texture.createView();
            const groups = samplers.map(sampler => device.createBindGroup({layout: pipeline.getBindGroupLayout(1), entries: [
                {binding: 0, resource: view}, {binding: 1, resource: sampler},
            ]}));
            image = {texture, groups}; images.set(id, image);
        }
        device.queue.writeTexture({texture: image.texture}, rgba, {bytesPerRow: width * 4}, [width, height]);
    }
    upload(0, 1, 1, new Uint8Array([255, 255, 255, 255]));
    return {
        canvas, device, limit: device.limits.maxTextureDimension2D, name: 'webgpu', close, upload, release,
        render(scene) {
            const v = scene.vertices.view, r = scene.records.view;
            const width = scene.width, height = scene.height;
            if (v.byteLength > device.limits.maxBufferSize || r.byteLength > device.limits.maxStorageBufferBindingSize) return false;
            if (scene.batches.length) {
                if (!vertices || vertices.size < v.byteLength) {
                    if (vertices) vertices.destroy();
                    vertices = device.createBuffer({size: v.byteLength, usage: GPUBufferUsage.VERTEX | GPUBufferUsage.COPY_DST});
                }
                if (!records || records.size < r.byteLength) {
                    if (records) records.destroy();
                    records = device.createBuffer({size: r.byteLength, usage: GPUBufferUsage.STORAGE | GPUBufferUsage.COPY_DST});
                    recordGroup = device.createBindGroup({layout: pipeline.getBindGroupLayout(0), entries: [{binding: 0, resource: {buffer: records}}]});
                }
                device.queue.writeBuffer(vertices, 0, v); device.queue.writeBuffer(records, 0, r);
            }

            function drawBatch(pass, batch) {
                pass.setPipeline(pipeline); pass.setVertexBuffer(0, vertices); pass.setBindGroup(0, recordGroup);
                pass.setBindGroup(1, images.get(batch.id).groups[Number(batch.linear)]);
                pass.draw(batch.count, 1, batch.first);
            }

            const encoder = device.createCommandEncoder();
            const hasBackdrop = scene.batches.some(batch => batch.backdrop);
            if (!hasBackdrop) {
                const pass = encoder.beginRenderPass({colorAttachments: [{
                    view: context.getCurrentTexture().createView(),
                    clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
                }]});
                for (const batch of scene.batches) drawBatch(pass, batch);
                pass.end(); device.queue.submit([encoder.finish()]);
                return true;
            }

            ensureBackdropTargets(width, height);
            let pass = encoder.beginRenderPass({colorAttachments: [{
                view: sceneView, clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            let backdropIndex = 0;
            for (const batch of scene.batches) {
                if (batch.backdrop) {
                    const paramsGroup = backdropParamsGroup(width, height, batch.backdrop.sigma, backdropIndex++);
                    pass.end();
                    applyBackdrop(encoder, width, height, batch.backdrop, paramsGroup);
                    pass = encoder.beginRenderPass({colorAttachments: [{
                        view: sceneView, loadOp: 'load', storeOp: 'store',
                    }]});
                    continue;
                }
                drawBatch(pass, batch);
            }
            pass.end();
            const finalPass = encoder.beginRenderPass({colorAttachments: [{
                view: context.getCurrentTexture().createView(),
                clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            finalPass.setPipeline(copyPipeline); finalPass.setBindGroup(0, sceneGroup); finalPass.draw(4); finalPass.end();
            device.queue.submit([encoder.finish()]);
            return true;
        },
    };
}
