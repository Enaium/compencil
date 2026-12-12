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
            return gpuScene(canvas, device, context, pipeline);
        }).catch(error => { context.unconfigure(); device.destroy(); throw error; });
    } catch (error) { device.destroy(); throw error; }
}

function gpuScene(canvas, device, context, pipeline) {
    const images = new Map();
    let vertices, records, recordGroup;
    function close() {
        context.unconfigure();
        for (const image of images.values()) image.texture.destroy();
        images.clear();
        if (vertices) vertices.destroy();
        if (records) records.destroy();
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
            const encoder = device.createCommandEncoder();
            const pass = encoder.beginRenderPass({colorAttachments: [{
                view: context.getCurrentTexture().createView(), clearValue: {r: 0, g: 0, b: 0, a: 0}, loadOp: 'clear', storeOp: 'store',
            }]});
            if (scene.batches.length) {
                pass.setPipeline(pipeline); pass.setVertexBuffer(0, vertices); pass.setBindGroup(0, recordGroup);
                for (const batch of scene.batches) {
                    pass.setBindGroup(1, images.get(batch.id).groups[Number(batch.linear)]);
                    pass.draw(batch.count, 1, batch.first);
                }
            }
            pass.end(); device.queue.submit([encoder.finish()]);
            return true;
        },
    };
}
