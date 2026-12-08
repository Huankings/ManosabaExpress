#version 150

in vec2 localPoint;
flat in vec2 halfSize;
flat in vec4 material;

out vec4 fragColor;

vec3 rose(float hue) {
    vec3 pink = vec3(1.0, 0.76, 0.84);
    vec3 lilac = vec3(0.73, 0.64, 0.93);
    vec3 pearl = vec3(0.55, 0.82, 0.85);
    vec3 wine = vec3(0.83, 0.50, 0.66);
    float stage = fract(hue) * 4.0;
    float blend = smoothstep(0.0, 1.0, fract(stage));
    if (stage < 1.0) return mix(pink, lilac, blend);
    if (stage < 2.0) return mix(lilac, pearl, blend);
    if (stage < 3.0) return mix(pearl, wine, blend);
    return mix(wine, pink, blend);
}

float roundedDistance(vec2 point, vec2 halfExtent, float radius) {
    vec2 edge = abs(point) - halfExtent + radius;
    return length(max(edge, 0.0)) + min(max(edge.x, edge.y), 0.0) - radius;
}

void main() {
    int style = int(material.r * 255.0 + 0.5);
    float highlight = material.g;
    float hue = material.b;
    vec2 uv = localPoint / max(halfSize * 2.0, vec2(0.01)) + 0.5;
    if (style >= 10 && style <= 13) {
        vec3 ink = vec3(0.043, 0.028, 0.051);
        float warm = 1.0 - smoothstep(0.0, 0.69, length((uv - vec2(0.66, 0.49)) * vec2(1.03, 1.48)));
        float cool = 1.0 - smoothstep(0.0, 0.58, length((uv - vec2(0.22, 0.15)) * vec2(1.13, 1.0)));
        float edge = smoothstep(0.2, 0.77, length((uv - 0.5) * vec2(1.02, 0.9)));
        if (style == 12) {
            fragColor = vec4(ink, (0.08 + 0.52 * edge) * material.a);
        } else if (style == 13) {
            fragColor = vec4(ink + warm * vec3(0.04, 0.012, 0.032), (0.63 + 0.19 * edge) * material.a);
        } else {
            vec3 velvet = ink + warm * vec3(0.153, 0.059, 0.085) + cool * vec3(0.054, 0.029, 0.057);
            float weave = smoothstep(0.28, 0.51, fract((localPoint.x + localPoint.y * 0.66) / 4.1));
            velvet *= 1.0 - 0.14 * weave * edge;
            if (style == 11) velvet = mix(ink, velvet, 0.31);
            fragColor = vec4(velvet, material.a);
        }
        return;
    }
    float corner = min(halfSize.y * 0.53, 5.8);
    if (style == 7 || style == 8 || style == 14) corner = min(halfSize.x, halfSize.y);
    if (style == 15) corner = 0.18;
    corner = min(corner, halfSize.x);
    float d = style == 9 ? length(localPoint) - halfSize.x : roundedDistance(localPoint, halfSize, corner);
    // 屏幕缩放和控件自身缩放都通过像素导数进入覆盖率，圆角和旋转时不会出现像素台阶。
    float aa = max(0.06, fwidth(d) * 0.64);
    float coverage = 1.0 - smoothstep(-aa, aa, d);
    float rim = max(aa * 0.70, style == 15 ? 0.31 : 0.57);
    float edgeCoverage = coverage - (1.0 - smoothstep(-rim - aa, -rim + aa, d));
    if (style == 17) {
        // 键盘焦点只画独立的细轮廓，不参与悬停底色、发光或按钮字距。
        fragColor = vec4(vec3(0.94, 0.78, 0.94), edgeCoverage * material.a);
        return;
    }
    vec3 conic = rose(atan(localPoint.y * 2.4, localPoint.x) / 6.2831853 + hue);
    vec3 top = vec3(0.221, 0.141, 0.214);
    vec3 bottom = vec3(0.087, 0.057, 0.105);
    float sheen = 1.0 - smoothstep(0.0, 0.94, length((uv - vec2(0.5, -0.17)) * vec2(1.0, 1.27)));
    if (style == 1 || style == 4) {
        top = vec3(0.332, 0.153, 0.244);
        bottom = vec3(0.154, 0.072, 0.145);
    }
    if (style == 3 || style == 4 || style == 16) {
        top += vec3(0.024, 0.0, 0.016);
        sheen *= 0.63;
    }
    if (style == 5) {
        top = vec3(0.142, 0.09, 0.155);
        bottom = vec3(0.079, 0.045, 0.095);
    }
    vec3 base = mix(top, bottom, smoothstep(0.0, 0.92, uv.y + 0.10 * (uv.x - 0.5)));
    base += vec3(0.21, 0.10, 0.18) * (highlight * 0.42 + sheen * 0.14);
    vec3 rimColor = mix(conic * 0.68, conic, 0.17 + 0.72 * highlight);
    if (style == 2) {
        base = mix(vec3(0.173, 0.149, 0.176), vec3(0.087, 0.080, 0.098), uv.y);
        rimColor = vec3(0.34, 0.31, 0.35);
    }
    float alpha = 0.95 * coverage;
    // 跨栏卡片经过两个列表的文字上方。卡面使用完整覆盖率，边缘仍沿同一个圆角抗锯齿。
    if (style == 16) alpha = coverage;
    if (style == 7) {
        base = mix(vec3(0.17, 0.044, 0.080), vec3(0.51, 0.13, 0.25),
                   smoothstep(0.57, 0.96, fract(localPoint.x * 0.17 + uv.y * 0.61 - hue)));
        edgeCoverage = 0.0;
    } else if (style == 8) {
        base = rose(uv.x * 0.70 - hue) * (1.0 - uv.y * 0.28);
        edgeCoverage *= 0.25;
    } else if (style == 14) {
        base = mix(vec3(1.0, 0.97, 0.99), vec3(0.85, 0.59, 0.80), uv.y);
    } else if (style == 9 || style == 15) {
        alpha = style == 9 ? 1.0 - smoothstep(0.3, 0.3 + aa * 2.0, abs(d)) : edgeCoverage * 0.72;
        base = style == 9 ? vec3(0.96, 0.69, 0.91) : vec3(0.70, 0.45, 0.58);
        edgeCoverage = 0.0;
    }
    if (highlight > 0.01 && d > 0.0 && style <= 6) {
        alpha = max(alpha, (1.0 - smoothstep(0.0, 5.0, d)) * (0.09 + 0.22 * highlight));
        base = mix(base, conic * 0.79, highlight * 0.66);
    }
    if (highlight > 0.93 && style != 2 && style <= 6) rimColor = mix(rimColor, vec3(1.0, 0.86, 0.95), 0.28);
    vec3 rgb = mix(base, rimColor, clamp(edgeCoverage / max(coverage, 0.05), 0.0, 1.0));
    fragColor = vec4(rgb, alpha * material.a);
}
