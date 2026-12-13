package orbita.render;

public final class Shaders {
    private Shaders() {
    }

    public static final String SCENE_VERT = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUV;
            layout(location = 3) in vec3 aColor;

            uniform mat4 uProj;
            uniform mat4 uView;
            uniform mat4 uModel;

            out vec3 vNormal;
            out vec2 vUV;
            out vec3 vColor;
            out vec3 vWorld;
            out float vDepth;

            void main() {
                vec4 world = uModel * vec4(aPos, 1.0);
                vec4 vp = uView * world;
                vDepth = -vp.z;
                gl_Position = uProj * vp;
                vNormal = mat3(uModel) * aNormal;
                vUV = aUV;
                vColor = aColor;
                vWorld = world.xyz;
            }
            """;

    public static final String SCENE_FRAG = """
            #version 330 core
            in vec3 vNormal;
            in vec2 vUV;
            in vec3 vColor;
            in vec3 vWorld;
            in float vDepth;

            uniform vec4 uColor;
            uniform sampler2D uTex;
            uniform int uUseTex;
            uniform int uUnlit;
            uniform int uTexAlpha;
            uniform vec3 uSunPos;
            uniform float uAmbient;
            uniform float uNear;
            uniform float uFar;

            out vec4 fragColor;

            void main() {
                vec4 base = uColor;
                if (uUseTex == 1) {
                    vec4 t = texture(uTex, vUV);
                    if (uTexAlpha == 1) {
                        base.rgb = t.rgb;
                        base.a *= t.a;
                    } else {
                        base *= t;
                    }
                }
                base.rgb *= vColor;

                vec3 rgb;
                if (uUnlit == 1) {
                    rgb = base.rgb;
                } else {
                    vec3 n = normalize(vNormal);
                    vec3 l = normalize(uSunPos - vWorld);
                    float ndl = max(dot(n, l), 0.0);
                    float wrap = ndl * 0.5 + 0.5;
                    float light = mix(0.32, 1.12, ndl) + 0.12 * wrap * wrap;
                    rgb = base.rgb * light * (0.55 + 0.45 * uAmbient);
                }

                float d = max(vDepth, 0.001);
                float logNear = log2(max(uNear, 0.001));
                float logFar = log2(max(uFar, 0.002));
                gl_FragDepth = clamp((log2(d) - logNear) / (logFar - logNear), 0.0, 1.0);

                if (base.a < 0.004) discard;
                fragColor = vec4(rgb, base.a);
            }
            """;

    public static final String ATMO_VERT = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uProj;
            uniform mat4 uView;
            uniform mat4 uModel;
            out vec3 vNormal;
            out vec3 vWorld;
            out float vDepth;
            void main() {
                vec4 world = uModel * vec4(aPos, 1.0);
                vec4 vp = uView * world;
                vDepth = -vp.z;
                vWorld = world.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                gl_Position = uProj * vp;
            }
            """;

    public static final String ATMO_FRAG = """
            #version 330 core
            in vec3 vNormal;
            in vec3 vWorld;
            in float vDepth;
            uniform vec3 uColor;
            uniform float uStrength;
            uniform float uNear;
            uniform float uFar;
            out vec4 fragColor;
            void main() {
                vec3 viewDir = normalize(-vWorld);
                float rim = 1.0 - max(dot(normalize(vNormal), viewDir), 0.0);
                rim = pow(rim, 2.6);
                float alpha = clamp(rim * uStrength, 0.0, 1.0);
                float d = max(vDepth, 0.001);
                float logNear = log2(max(uNear, 0.001));
                float logFar = log2(max(uFar, 0.002));
                gl_FragDepth = clamp((log2(d) - logNear) / (logFar - logNear), 0.0, 1.0);
                if (alpha < 0.003) discard;
                fragColor = vec4(uColor, alpha);
            }
            """;

    public static final String POINT_VERT = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec4 aColor;
            layout(location = 2) in float aSize;
            uniform mat4 uProj;
            uniform mat4 uView;
            uniform float uScale;
            uniform int uFixedSize;
            out vec4 vColor;
            out float vDepth;
            void main() {
                vec4 vp = uView * vec4(aPos, 1.0);
                vDepth = -vp.z;
                gl_Position = uProj * vp;
                float size = aSize;
                if (uFixedSize == 0) {
                    size = uScale * aSize / max(gl_Position.w, 0.1);
                }
                gl_PointSize = clamp(size, 1.0, 160.0);
                vColor = aColor;
            }
            """;

    public static final String POINT_FRAG = """
            #version 330 core
            in vec4 vColor;
            in float vDepth;
            uniform int uSoft;
            uniform float uNear;
            uniform float uFar;
            out vec4 fragColor;
            void main() {
                vec4 color = vColor;
                if (uSoft == 1) {
                    vec2 p = gl_PointCoord * 2.0 - 1.0;
                    float r = dot(p, p);
                    if (r > 1.0) discard;
                    float a = 1.0 - r;
                    color.a *= a * a;
                }
                float d = max(vDepth, 0.001);
                float logNear = log2(max(uNear, 0.001));
                float logFar = log2(max(uFar, 0.002));
                gl_FragDepth = clamp((log2(d) - logNear) / (logFar - logNear), 0.0, 1.0);
                fragColor = color;
            }
            """;

    public static final String STAR_VERT = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aColor;
            uniform mat4 uProj;
            uniform mat4 uView;
            uniform float uSize;
            out vec3 vColor;
            void main() {
                gl_Position = uProj * uView * vec4(aPos, 1.0);
                gl_PointSize = uSize;
                vColor = aColor;
            }
            """;

    public static final String STAR_FRAG = """
            #version 330 core
            in vec3 vColor;
            uniform float uAlpha;
            out vec4 fragColor;
            void main() {
                vec2 p = gl_PointCoord * 2.0 - 1.0;
                float r = dot(p, p);
                if (r > 1.0) discard;
                float a = (1.0 - r) * uAlpha;
                fragColor = vec4(vColor, a);
            }
            """;

    public static final String SKY_VERT = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            out vec2 vUV;
            void main() {
                vUV = aPos.xy * 0.5 + 0.5;
                gl_Position = vec4(aPos.xy, 0.999, 1.0);
            }
            """;

    public static final String SKY_FRAG = """
            #version 330 core
            in vec2 vUV;
            uniform vec3 uHorizon;
            uniform vec3 uTop;
            uniform float uAtmo;
            out vec4 fragColor;
            void main() {
                float t = clamp(vUV.y, 0.0, 1.0);
                vec3 col = mix(uHorizon, uTop, pow(t, 0.72));
                float haze = exp(-pow((t - 0.06) * 7.0, 2.0)) * uAtmo;
                col += vec3(0.10, 0.05, 0.02) * haze;
                fragColor = vec4(col, 1.0);
            }
            """;

    public static final String UI_VERT = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            layout(location = 2) in vec4 aColor;
            uniform mat4 uProj;
            out vec2 vUV;
            out vec4 vColor;
            void main() {
                gl_Position = uProj * vec4(aPos, 0.0, 1.0);
                vUV = aUV;
                vColor = aColor;
            }
            """;

    public static final String UI_FRAG = """
            #version 330 core
            in vec2 vUV;
            in vec4 vColor;
            uniform sampler2D uTex;
            uniform int uUseTex;
            out vec4 fragColor;
            void main() {
                vec4 c = vColor;
                if (uUseTex == 1) {
                    c *= texture(uTex, vUV);
                }
                if (c.a < 0.002) discard;
                fragColor = c;
            }
            """;
}
