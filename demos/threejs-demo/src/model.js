import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { STLLoader } from 'three/addons/loaders/STLLoader.js';

/** 解析独立模型文件，保留 GLB 的节点层次、材质和内嵌贴图。 */
export async function parseModel(name, bytes) {
    if (/\.stl$/i.test(name)) {
        // 二进制 STL 每个三角面占 50 字节，先核对声明的面数，再由解析器分配内存。
        const header = new DataView(bytes);
        const length = 84 + header.getUint32(80, true) * 50;
        if (
            length !== bytes.byteLength &&
            !new TextDecoder().decode(bytes.slice(0, 10)).startsWith('solid')
        ) {
            throw new Error('STL 面数与文件长度不符');
        }
        const geometry = new STLLoader().parse(bytes);
        return new THREE.Mesh(
            geometry,
            new THREE.MeshStandardMaterial({
                vertexColors: !!geometry.hasColors,
                color: geometry.hasColors ? 0xffffff : 0xd8dce2,
            }),
        );
    }

    // 本地打开文件时只允许访问内嵌资源，不自动请求模型中引用的外部地址。
    const manager = new THREE.LoadingManager();
    manager.setURLModifier((url) => {
        if (/^(blob:|data:)/i.test(url)) return url;
        throw new Error('请使用内嵌纹理和几何数据的 GLB 文件');
    });
    const { scene, parser } = await new GLTFLoader(manager).parseAsync(bytes, '');
    // GLTFLoader 为未指定材质的网格创建默认金属材质。只调整这些网格，保留用户自定义的白色材质。
    scene.traverse((node) => {
        if (!node.isMesh) return;
        for (const material of [node.material].flat()) {
            if (parser.associations.get(material)?.materials !== undefined || material.vertexColors) continue;
            material.color.set(0xd8dce2);
            material.metalness = 0.04;
            material.roughness = 0.68;
            material.flatShading = false;
        }
    });
    return scene;
}

/** 统计实际绘制的网格，统一展示尺度。只调整容器，不改动模型顶点或下载内容。 */
export function prepareModel(root) {
    let vertices = 0;
    let triangles = 0;
    root.traverse((node) => {
        if (!node.isMesh) return;
        const geometry = node.geometry;
        const count = geometry.attributes.position.count;
        vertices += count;
        triangles += (geometry.index?.count ?? count) / 3;
        if (!geometry.attributes.normal) geometry.computeVertexNormals();
    });

    const bounds = new THREE.Box3().setFromObject(root, true);
    const size = bounds.getSize(new THREE.Vector3());
    const longest = Math.max(size.x, size.y, size.z);
    if (!triangles || !Number.isFinite(longest) || longest <= 0) throw new Error('没有有效的网格');
    const group = new THREE.Group();
    group.add(root);
    const scale = 2 / longest;
    group.scale.setScalar(scale);
    group.position.copy(bounds.getCenter(new THREE.Vector3())).multiplyScalar(-scale);
    return { group, size: size.multiplyScalar(scale), vertices, triangles };
}

/** 释放同一场景内共享的几何、材质和纹理，避免连续切换大模型时显存不断增长。 */
export function disposeModel(root) {
    const assets = new Set();
    root.traverse((node) => {
        if (node.geometry) assets.add(node.geometry);
        if (node.skeleton) assets.add(node.skeleton);
        for (const material of [node.material].flat().filter(Boolean)) {
            assets.add(material);
            for (const value of Object.values(material)) {
                if (value?.isTexture) assets.add(value);
            }
        }
    });
    for (const asset of assets) {
        if (asset.isTexture) asset.image?.close?.();
        asset.dispose();
    }
}
