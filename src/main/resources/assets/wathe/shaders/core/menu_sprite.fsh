#version 150

uniform sampler2D Sampler0;
uniform vec2 Veil;

in vec2 uv;
in vec4 tint;
in vec2 screenPoint;

out vec4 fragColor;

// 只对高分辨率 V2 零件的缩小绘制做抗锯齿。以预乘色求平均，让小窗格和蝶翼边缘
// 保留金线而不会产生黑边。没有改变原版纹理或其他模组的纹理过滤状态。
vec4 inkSample(vec2 at) {
    vec4 col = texture(Sampler0,at);
    return vec4(col.rgb*col.a,col.a);
}

void main() {
    if (Veil.x > 0.0) {
        // 与 ExpressTrialArt 的蝶群坐标共用这条由左下向右上掠过的墨迹边界。
        // 只丢弃当前 UI 的像素，下面是真实世界首帧，绝不采样或复制世界的颜色附件。
        float x = screenPoint.x;
        float v = Veil.x;
        float y = 1.36 + x * Veil.y * .49 - v * (Veil.y * .49 + 1.77)
              + min(1., Veil.y) * (.065*sin(x*9.+v*5.) + .024*cos(x*19.-v*4.)
              + .005*sin(x*53.) + .002*sin(x*161.));
        if (screenPoint.y > y) discard;
    }
    if (uv.x < -1.0) {
        // 独立线段把 UV.y 编为横跨笔画的 [-1,1]，负 U 不占用普通图集坐标。
        float coverage = 1.0 - smoothstep(.34, 1., abs(uv.y));
        fragColor = vec4(tint.rgb, tint.a * coverage);
        return;
    }
    if (uv.x >= 1.99) {
        vec2 st = uv-vec2(2.,0.);
        vec2 px = vec2(textureSize(Sampler0,0));
        vec2 dx = dFdx(st), dy = dFdy(st);
        float footprint = max(length(dx*px),length(dy*px));
        if (footprint > 1.92) {
            vec4 c=vec4(0.);
            if (footprint > 3.35) {
                for (int i=-1; i<=1; i++) for (int j=-1; j<=1; j++) {
                    c += inkSample(st + (float(i)*dx+float(j)*dy)/3.);
                }
                c /= 9.;
            } else {
                dx *= .25; dy *= .25;
                c = .25*(inkSample(st-dx-dy)+inkSample(st+dx-dy)+inkSample(st-dx+dy)+inkSample(st+dx+dy));
            }
            fragColor=vec4(c.rgb/max(.001,c.a),c.a)*tint;
        } else fragColor=texture(Sampler0,st)*tint;
    } else fragColor = texture(Sampler0, uv) * tint;
}
