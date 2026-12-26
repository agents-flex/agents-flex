import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import { disposeModel } from './model.js';

/** 地面网格随距离逐渐淡出，像素导数用于减轻远处的锯齿和闪烁。 */
function createFloor() {
    const material = new THREE.ShaderMaterial({
        transparent: true,
        depthWrite: false,
        uniforms: { showGrid: { value: true } },
        vertexShader: `
      varying vec2 point;
      void main() {
        point = position.xy;
        gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.);
      }`,
        fragmentShader: `
      varying vec2 point;
      uniform bool showGrid;
      void main() {
        vec2 coord = point * 3.;
        vec2 line = abs(fract(coord - 0.5) - 0.5) / fwidth(coord);
        float grid = 1. - min(min(line.x, line.y), 1.);
        float distance2 = dot(point, point);
        float opacity = showGrid ? grid * .18 * exp(-distance2 * .055) : 0.;
        float shadow = .83 * exp(-distance2 * 3.3);
        gl_FragColor = vec4(vec3(.68 * opacity / max(.001, opacity + shadow)), opacity + shadow);
      }`,
    });
    const floor = new THREE.Mesh(new THREE.PlaneGeometry(24, 24), material);
    floor.rotation.x = -Math.PI / 2;
    return floor;
}

/** 创建一个按需重绘的查看器。相机、灯光和辅助对象始终复用，只替换模型容器。 */
export function createViewer(canvas, axes) {
    const context = axes.getContext('2d');
    const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(32, 1, 0.01, 100);
    const controls = new OrbitControls(camera, canvas);
    controls.autoRotateSpeed = 1.5;
    controls.minDistance = 0.3;
    controls.maxDistance = 16;
    const floor = createFloor();
    const white = new THREE.MeshStandardMaterial({ color: 0xe3e3e3, roughness: 0.78 });
    const wire = new THREE.MeshBasicMaterial({ color: 0xffac74, wireframe: true });
    const key = new THREE.DirectionalLight(0xfff5e9, 2.05);
    key.position.set(-3, 5, 4);
    const rim = new THREE.DirectionalLight(0xd8e4ff, 2.1);
    rim.position.set(2, 3, -4);
    scene.add(new THREE.HemisphereLight(0xf8faff, 0xbac2d1, 1.3), key, rim, floor);

    let current;
    let mode = 'material';
    let frame;
    let previousTime;

    /** 白模与线框仅覆盖模型的渲染材质，地面仍使用原有的网格着色器。 */
    function render(time) {
        frame = undefined;
        if (controls.autoRotate) {
            controls.update(Math.min((time - (previousTime ?? time)) / 1000, 0.1));
            previousTime = time;
            requestRender();
        }
        scene.overrideMaterial = mode === 'wire' ? wire : mode === 'white' ? white : null;
        renderer.render(scene, camera);
        drawAxes(context, camera);
    }

    /** 同一帧内多个事件只触发一次绘制。静止时不持续占用 GPU。 */
    function requestRender() {
        frame ??= requestAnimationFrame(render);
    }
    floor.material.allowOverride = false;
    controls.addEventListener('change', requestRender);

    /** 根据工具栏之间的可见区域取景，避免手机窄屏或较矮的横屏遮挡模型。 */
    function reset() {
        if (!current) return;
        const { clientWidth: width, clientHeight: height } = canvas;
        const top = canvas.parentElement.querySelector('.top');
        const bottom = canvas.parentElement.querySelector('.bottom');
        const upper = top.offsetTop + top.offsetHeight;
        const lower = bottom.offsetTop;
        const available = Math.max(height * 0.25, lower - upper);
        // 光轴对准可用区域中心，保持模型中心和轨道旋转中心重合。
        camera.setViewOffset(width, height, 0, (height - lower - upper) / 2, width, height);
        const { x, y } = current.size;
        controls.target.set(0, 0, 0);
        camera.position.set(-0.53, x > y ? 0.53 : 0.22, 1).normalize();
        camera.lookAt(controls.target);

        // 在初始视角的坐标系中度量网格，包含把手等偏离中心的突出部分。
        // 相机方向只由模型决定，缩放窗口或重置时可复用投影包围盒。
        if (!current.viewBounds) {
            const guide = new THREE.Group();
            guide.quaternion.copy(camera.quaternion).invert();
            guide.add(current.group);
            current.viewBounds = new THREE.Box3().setFromObject(guide, true);
            scene.add(current.group);
        }
        const { min, max } = current.viewBounds;
        const halfHeight = (Math.max(max.y, -min.y) * height) / available;
        const halfWidth = Math.max(max.x, -min.x) / camera.aspect;
        const slope = Math.tan(THREE.MathUtils.degToRad(camera.fov / 2));
        const distance = Math.max(halfHeight, halfWidth) / (slope * 0.96) + max.z;
        camera.position.setLength(distance);
        controls.update();
        requestRender();
    }

    new ResizeObserver(() => {
        const { clientWidth: width, clientHeight: height } = canvas;
        if (!width || !height) return;

        renderer.setSize(width, height, false);
        reset();
    }).observe(canvas);

    return {
        /** 模型解析成功后再替换旧场景，加载失败时仍能操作之前的模型。 */
        show(model) {
            if (current) {
                scene.remove(current.group);
                disposeModel(current.group);
            }
            current = model;
            floor.position.y = -model.size.y / 2 - 0.005;
            reset();
        },
        reset,
        /** 沿当前视线缩放，保留用户平移后的观察中心。 */
        zoom(factor) {
            camera.position.sub(controls.target).multiplyScalar(factor).add(controls.target);
            controls.update();
        },
        /** 切换材质、白模或线框显示。 */
        setMode(value) {
            mode = value;
            requestRender();
        },
        /** 切换地面网格，保留接触阴影。 */
        setGrid(visible) {
            floor.material.uniforms.showGrid.value = visible;
            requestRender();
        },
        /** 使用实际帧间隔控制旋转速度，暂停后立即停止刷新。 */
        setRotation(enabled) {
            controls.autoRotate = enabled;
            previousTime = undefined;
            requestRender();
        },
    };
}

/** 将世界坐标轴投影到屏幕右下角，辅助判断相机绕模型旋转后的方向。 */
function drawAxes(ctx, camera) {
    const rotation = camera.quaternion.clone().invert();
    ctx.clearRect(0, 0, 176, 176);
    ctx.font = 'bold 20px sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    const axes = [
        ['X', '#fa7981', new THREE.Vector3(1, 0, 0)],
        ['Y', '#9cdb85', new THREE.Vector3(0, 1, 0)],
        ['Z', '#75adff', new THREE.Vector3(0, 0, 1)],
    ];
    for (const [, , axis] of axes) axis.applyQuaternion(rotation).multiplyScalar(61);
    // 远端先画，避免相机转到另一侧时标记的遮挡顺序错误。
    axes.sort((a, b) => a[2].z - b[2].z);
    for (const [label, color, { x, y }] of axes) {
        ctx.strokeStyle = ctx.fillStyle = color;
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.moveTo(88, 88);
        ctx.lineTo(88 + x, 88 - y);
        ctx.stroke();
        ctx.beginPath();
        ctx.arc(88 + x, 88 - y, 13, 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = '#17191e';
        ctx.fillText(label, 88 + x, 89 - y);
    }
}
