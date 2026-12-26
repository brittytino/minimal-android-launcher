// The companion: a small fox, modelled with signed distance functions and ray marched.
// Units: the fox is about 2 units high and stands on the ground at y = GROUND.
precision highp float;

uniform vec2 uResolution;
uniform float uTime;
uniform vec2 uLook;     // where the head points, -1..1
uniform float uYaw;     // rotation of the whole body in radians
uniform float uLid;     // 0 = eyes open, 1 = closed
uniform float uCalm;    // 0 = standing, 1 = sitting in meditation
uniform float uSleep;   // 0 = awake, 1 = curled up asleep
uniform float uWave;    // 0..1, raises the right paw
uniform float uHop;     // height above the ground
uniform float uBreath;  // -1..1
uniform float uJoy;     // 0..1, smile and wagging tail
uniform float uRank;    // index of the rank, decides what the fox wears
uniform vec3 uLight;    // color of the main light
uniform vec3 uSky;      // color of the light from above

const float GROUND = -1.08;
const float FUR = 1.0;
const float CREAM = 2.0;
const float EYE = 3.0;
const float NOSE = 4.0;
const float SCARF = 5.0;
const float PHONES = 6.0;
const float GLASSES = 7.0;
const float STAR = 8.0;
const float SOCK = 9.0;

mat2 rot(float a) {
    float s = sin(a), c = cos(a);
    return mat2(c, -s, s, c);
}

float smin(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}

float ellipsoid(vec3 p, vec3 r) {
    float k0 = length(p / r);
    float k1 = length(p / (r * r));
    return k0 * (k0 - 1.0) / max(k1, 1e-4);
}

// capsule whose radius changes from ra to rb
float limb(vec3 p, vec3 a, vec3 b, float ra, float rb) {
    vec3 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h) - mix(ra, rb, h);
}

float torus(vec3 p, float radius, float thickness) {
    return length(vec2(length(p.xz) - radius, p.y)) - thickness;
}

vec2 nearer(vec2 a, vec2 b) { return a.x < b.x ? a : b; }

vec3 headCenter() {
    vec3 c = vec3(0.0, 0.30, 0.04);
    c = mix(c, vec3(0.0, 0.22, 0.06), uCalm);
    c = mix(c, vec3(-0.40, -0.60, 0.42), uSleep);
    return c + vec3(0.0, 0.025 * uBreath * (1.0 - uSleep * 0.6), 0.0);
}

// world space (relative to the feet) to head space
vec3 toHead(vec3 p) {
    vec3 q = p - headCenter();
    float awake = 1.0 - uSleep;
    q.xy = rot(-0.10 * awake - 0.05 * sin(uTime * 0.7) * awake + 0.30 * uSleep) * q.xy;
    q.yz = rot(uLook.y * 0.35 * awake - 0.10 * uCalm) * q.yz;
    q.xz = rot(uLook.x * 0.55 * awake) * q.xz;
    return q;
}

vec2 map(vec3 p) {
    p.y -= uHop;
    // squash on the ground, stretch in the air
    float stretch = 1.0 + clamp(uHop, -0.2, 0.3) * 0.35;
    p.y = (p.y - GROUND) / stretch + GROUND;

    float awake = 1.0 - uSleep;
    float d;
    vec2 res;

    // --- body
    vec3 bodyCenter = mix(vec3(0.0, -0.56, 0.0), vec3(0.0, -0.66, 0.0), uCalm);
    vec3 bodySize = mix(vec3(0.43, 0.47, 0.38), vec3(0.50, 0.42, 0.42), uCalm);
    bodyCenter = mix(bodyCenter, vec3(0.16, -0.77, -0.02), uSleep);
    bodySize = mix(bodySize, vec3(0.70, 0.35, 0.50), uSleep);
    bodySize *= 1.0 + 0.035 * uBreath;
    float body = ellipsoid(p - bodyCenter, bodySize);

    // --- legs, side = -1 for the left one
    float side = p.x < 0.0 ? -1.0 : 1.0;
    vec3 m = vec3(abs(p.x), p.yz);
    float feet = ellipsoid(m - vec3(0.24, -0.97, 0.16), vec3(0.17, 0.12, 0.25));
    vec3 k = p - vec3(side * 0.34, -0.96, 0.26);
    k.xz = rot(side * 1.05) * k.xz;
    float crossed = ellipsoid(k, vec3(0.17, 0.12, 0.34));
    float curled = ellipsoid(p - vec3(-0.02, -0.98, 0.46), vec3(0.34, 0.10, 0.13));
    float legs = mix(mix(feet, crossed, uCalm), curled, uSleep);
    body = smin(body, legs, 0.12);

    // --- arms
    vec3 shoulder = vec3(side * 0.33, -0.34, 0.08);
    vec3 paw = vec3(side * 0.47, -0.70 + 0.02 * uBreath, 0.22);
    paw = mix(paw, vec3(side * 0.42, -0.74, 0.40), uCalm);
    if (side > 0.0) {
        vec3 up = vec3(0.80 + 0.10 * sin(uTime * 9.0), 0.10, 0.26);
        paw = mix(paw, up, uWave);
    }
    shoulder = mix(shoulder, vec3(-0.12 + side * 0.10, -0.80, 0.30), uSleep);
    paw = mix(paw, vec3(-0.40 + side * 0.16, -0.99, 0.62), uSleep);
    float arm = limb(p, shoulder, paw, 0.105, 0.125);
    body = smin(body, arm, 0.10);
    res = vec2(body, FUR);

    // --- tail, swings to one side
    float wag = sin(uTime * mix(1.6, 7.0, uJoy)) * mix(0.10, 0.20, uJoy) * awake;
    vec3 t0 = mix(vec3(0.10, -0.82, -0.30), vec3(0.60, -0.86, -0.18), uSleep);
    vec3 t1 = mix(vec3(0.70 + wag * 0.5, -0.72, -0.36), vec3(0.92, -0.88, 0.22), uSleep);
    vec3 t2 = mix(vec3(0.98 + wag, -0.16, -0.30), vec3(0.62, -0.88, 0.62), uSleep);
    vec3 t3 = mix(vec3(0.82 + wag * 1.5, 0.26, -0.26), vec3(0.14, -0.90, 0.72), uSleep);
    float tail = limb(p, t0, t1, 0.09, 0.22);
    tail = smin(tail, limb(p, t1, t2, 0.22, 0.24), 0.10);
    tail = smin(tail, limb(p, t2, t3, 0.24, 0.05), 0.12);
    res.x = smin(res.x, tail, 0.05);

    // --- head
    vec3 h = toHead(p);
    // far away from it the exact shape doesn't matter, this saves half of the work
    float around = length(h - vec3(0.0, 0.18, 0.0)) - 1.10;
    if (around > 0.15) {
        res = nearer(res, vec2(around, FUR));
    } else {
        vec3 a = vec3(abs(h.x), h.yz);
        float head = ellipsoid(h, vec3(0.62, 0.52, 0.50));
        head = smin(head, ellipsoid(a - vec3(0.36, -0.16, 0.10), vec3(0.30, 0.25, 0.30)), 0.20);
        head = smin(head, ellipsoid(h - vec3(0.0, -0.17, 0.47), vec3(0.19, 0.13, 0.20)), 0.16);
        // tuft
        head = smin(head, limb(h, vec3(0.02, 0.44, 0.16), vec3(0.16, 0.66, 0.16), 0.09, 0.015), 0.10);

        // ears: the right one is a little tired
        float right = step(0.0, h.x);
        float twitch = 0.05 * smoothstep(0.93, 1.0, sin(uTime * 1.3)) * awake;
        vec3 tip = mix(vec3(0.52 + twitch, 1.00, -0.04), vec3(0.66 + twitch, 0.86, 0.10), right);
        tip = mix(tip, vec3(0.74, 0.70, -0.06), uSleep * 0.6);
        vec3 earPoint = a;
        float ear = limb(earPoint * vec3(1.0, 1.0, 1.7), vec3(0.36, 0.40, 0.0), tip * vec3(1.0, 1.0, 1.7), 0.235, 0.035) * 0.72;
        head = smin(head, ear, 0.10);
        res = nearer(res, vec2(head, FUR));

        // --- face
        float eye = ellipsoid(a - vec3(0.245, 0.015, 0.425), vec3(0.108, 0.140, 0.085 - 0.035 * uLid));
        res = nearer(res, vec2(eye, EYE));
        res = nearer(res, vec2(ellipsoid(h - vec3(0.0, -0.095, 0.655), vec3(0.062, 0.044, 0.040)), NOSE));

        // --- what was earned: headphones and glasses
        if (uRank > 1.5) {
            // headphones
            vec3 b = h - vec3(0.0, 0.03, -0.02);
            float band = length(vec2(length(b.xy * vec2(1.0, 1.10)) - 0.665, b.z)) - 0.035;
            band = max(band, -b.y);
            float cup = ellipsoid(vec3(abs(b.x), b.yz) - vec3(0.645, -0.03, 0.0), vec3(0.105, 0.20, 0.20));
            res = nearer(res, vec2(min(band, cup), PHONES));
        }
        if (uRank > 2.5) {
            // round glasses
            vec3 g = a - vec3(0.245, 0.015, 0.545);
            float rim = length(vec2(length(g.xy) - 0.185, g.z)) - 0.017;
            float bridge = limb(a, vec3(0.0, 0.05, 0.565), vec3(0.065, 0.045, 0.555), 0.015, 0.015);
            res = nearer(res, vec2(min(rim, bridge), GLASSES));
        }
    }

    // scarf and star
    if (uRank > 0.5) {
        vec3 s = p - mix(vec3(0.0, -0.205, 0.03), vec3(-0.12, -0.74, 0.16), uSleep);
        s.y -= 0.03 * sin(atan(s.z, s.x) * 3.0);
        s.xy = rot(0.08) * s.xy;
        float scarf = torus(s * vec3(1.0, 0.85, 1.0), 0.30, 0.105);
        float blow = 0.05 * sin(uTime * 2.2) * awake;
        vec3 e = mix(vec3(-0.44 + blow, -0.66, 0.40 + blow), vec3(-0.75, -0.98, 0.35), uSleep);
        vec3 knot = mix(vec3(-0.20, -0.25, 0.34), vec3(-0.45, -0.84, 0.30), uSleep);
        float end = limb((p - knot) * vec3(1.0, 1.0, 1.5), vec3(0.0), (e - knot) * vec3(1.0, 1.0, 1.5), 0.07, 0.105) * 0.7;
        res = nearer(res, vec2(smin(scarf, end, 0.06), SCARF));
    }
    if (uRank > 3.5) {
        // a star of its own
        vec3 s = p - vec3(-0.86 + 0.05 * sin(uTime * 0.9), 0.62 + 0.07 * sin(uTime * 1.7), 0.18);
        s.xz = rot(uTime * 0.9) * s.xz;
        float angle = atan(s.x, s.y);
        float spikes = 0.115 + 0.040 * cos(angle * 5.0);
        float star = (length(s * vec3(1.0, 1.0, 2.0)) - spikes) * 0.45;
        res = nearer(res, vec2(star, STAR));
    }
    return res;
}

vec3 normalAt(vec3 p) {
    vec2 e = vec2(0.0025, -0.0025);
    return normalize(
        e.xyy * map(p + e.xyy).x + e.yyx * map(p + e.yyx).x +
        e.yxy * map(p + e.yxy).x + e.xxx * map(p + e.xxx).x);
}

float shadowAt(vec3 p, vec3 l) {
    float res = 1.0;
    float t = 0.05;
    for (int i = 0; i < 9; i++) {
        float d = map(p + l * t).x;
        res = min(res, 7.0 * d / t);
        t += clamp(d, 0.07, 0.28);
        if (res < 0.02) break;
    }
    res = clamp(res, 0.0, 1.0);
    return res * res * (3.0 - 2.0 * res);
}

float occlusionAt(vec3 p, vec3 n) {
    float o = 0.0;
    o += 0.06 - map(p + n * 0.06).x;
    o += (0.16 - map(p + n * 0.16).x) * 0.6;
    o += (0.30 - map(p + n * 0.30).x) * 0.35;
    return clamp(1.0 - 1.9 * o, 0.0, 1.0);
}

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x),
            mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
        mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
            mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

// markings of the fur, painted in body and head space
vec3 furColor(vec3 p, vec3 n) {
    vec3 orange = uRank > 4.5 ? vec3(1.00, 0.66, 0.16) : vec3(0.96, 0.40, 0.12);
    vec3 cream = vec3(1.0, 0.89, 0.76);
    vec3 dark = vec3(0.24, 0.11, 0.10);
    vec3 color = orange;

    p.y -= uHop;
    vec3 h = toHead(p);
    bool isHead = ellipsoid(h, vec3(0.74, 0.62, 0.66)) < 0.06 || (h.y > 0.38 && uSleep < 0.5);
    if (isHead) {
        vec3 a = vec3(abs(h.x), h.yz);
        // mask: cheeks and muzzle
        float edge = 0.02 * noise(h * 22.0);
        float mask = length((a.xy - vec2(0.33, -0.25)) / vec2(0.30, 0.25)) - 1.0;
        mask = min(mask, length((a.xy - vec2(0.0, -0.24)) / vec2(0.26, 0.20)) - 1.0);
        mask = min(mask, length((a.xy - vec2(0.17, 0.225)) / vec2(0.075, 0.045)) - 1.0);
        color = mix(color, cream, smoothstep(0.10, -0.10, mask + edge * 4.0) * smoothstep(0.02, 0.16, h.z));
        // blush
        color = mix(color, vec3(1.0, 0.46, 0.38), 0.55 * smoothstep(0.13, 0.02, length((a.xy - vec2(0.40, -0.13)) * vec2(0.8, 1.2))) * step(0.0, h.z));
        // inside of the ears and their dark tips
        float inner = smoothstep(0.02, 0.07, h.z) * smoothstep(0.135, 0.085, abs(a.x - 0.36 - (a.y - 0.45) * 0.30) + max(a.y - 0.50, 0.0) * 0.18) * smoothstep(0.42, 0.52, a.y);
        color = mix(color, vec3(1.0, 0.72, 0.62), inner * step(0.2, a.x));
        color = mix(color, dark, smoothstep(0.76, 0.86, a.y) * step(0.3, a.x));
        // smile
        float w = abs(h.x);
        float lip = h.y + 0.205 - 0.050 * uJoy * w * 8.0 - 0.55 * w * w * 6.0 + 0.055 * sin(min(w * 21.0, 3.14159)) ;
        float mouth = smoothstep(0.016, 0.006, abs(lip)) * smoothstep(0.155, 0.135, w) * step(0.35, h.z);
        mouth = max(mouth, smoothstep(0.013, 0.005, w) * step(-0.205, h.y) * step(h.y, -0.12) * step(0.4, h.z));
        color = mix(color, dark, mouth * 0.9);
    } else {
        float belly = length((p - mix(vec3(0.0, -0.58, 0.40), vec3(-0.1, -0.85, 0.5), uSleep)) / vec3(0.27, 0.34, 0.34)) - 1.0;
        color = mix(color, cream, smoothstep(0.12, -0.12, belly + 0.1 * noise(p * 20.0)));
        // socks and paws
        float sock = smoothstep(-0.86, -0.93, p.y) * step(0.02, p.z) * (1.0 - uSleep);
        vec3 raised = p - vec3(0.80 + 0.10 * sin(uTime * 9.0), 0.10, 0.26);
        sock = max(sock, uWave * smoothstep(0.24, 0.17, length(raised)));
        vec3 paw = vec3(abs(p.x), p.yz) - mix(vec3(0.47, -0.70, 0.22), vec3(0.42, -0.74, 0.40), uCalm);
        sock = max(sock, (1.0 - uSleep) * smoothstep(0.17, 0.12, length(paw)));
        color = mix(color, dark, sock);
        // tip of the tail
        float tipTail = mix(smoothstep(-0.02, 0.06, p.y + 0.05 * noise(p * 14.0)) * step(0.45, p.x), smoothstep(0.42, 0.32, length(p - vec3(0.16, -0.90, 0.72))), uSleep);
        color = mix(color, cream, tipTail);
    }
    return color;
}

vec4 render(vec2 uv) {
    // camera slightly above the fox
    vec3 ro = vec3(0.0, 0.22, 6.2);
    vec3 rd = normalize(vec3(uv * 0.284 - vec2(-0.022, 0.022), -1.0));
    ro.xz = rot(uYaw) * ro.xz;
    rd.xz = rot(uYaw) * rd.xz;

    // Only rays which come close to the fox have to be marched.
    vec3 center = vec3(0.05, uHop * 0.5 - 0.02, 0.0);
    float along = dot(center - ro, rd);
    float miss = length(ro + rd * along - center);
    float reach = 1.62 + uHop * 0.5;

    float t = along - reach;
    float far = along + reach;
    float closest = 1.0;
    float closestT = t;
    vec2 hit = vec2(1.0, 0.0);
    bool found = false;
    if (miss < reach) {
        for (int i = 0; i < 52; i++) {
            hit = map(ro + rd * t);
            if (hit.x < closest) { closest = hit.x; closestT = t; }
            if (hit.x < 0.004) { found = true; break; }
            t += hit.x * 0.92;
            if (t > far) break;
        }
    }

    vec3 light = normalize(vec3(-0.55, 0.85, 0.75));
    light.xz = rot(uYaw) * light.xz;

    // soft shadow on the ground
    vec4 ground = vec4(0.0);
    if (rd.y < 0.0) {
        vec3 g = ro + rd * ((GROUND - ro.y) / rd.y);
        vec2 c = g.xz - mix(vec2(0.08, -0.02), vec2(0.18, 0.12), uSleep);
        float r = length(c / mix(vec2(0.80, 0.42), vec2(1.05, 0.62), uSleep));
        ground.a = 0.42 * smoothstep(1.05, 0.15, r) / (1.0 + 3.0 * max(uHop, 0.0));
    }

    // A ray which only just misses belongs to the outline, there it covers a part of the pixel.
    float pixel = 2.0 * 0.284 * 6.2 / uResolution.y;
    float cover = 1.0;
    if (!found) {
        cover = 1.0 - smoothstep(0.004, 0.004 + 1.3 * pixel, closest);
        if (cover <= 0.0) return vec4(0.0, 0.0, 0.0, ground.a);
        t = closestT;
        hit = map(ro + rd * t);
    }

    vec3 p = ro + rd * t;
    vec3 n = normalAt(p);
    vec3 v = -rd;
    float material = hit.y;
    vec3 color;
    float gloss = 0.0;
    float shininess = 20.0;
    float fuzz = 0.0;
    vec3 emission = vec3(0.0);

    if (material < 1.5) {
        // short fur: strands which run along the body
        vec3 s = p * vec3(70.0, 24.0, 70.0);
        float f = noise(s) * 0.65 + noise(s * 2.1) * 0.35;
        n = normalize(n + (vec3(noise(s + 3.1), noise(s + 7.7), noise(s + 13.3)) - 0.5) * 0.30);
        color = furColor(p, n) * (0.84 + 0.30 * f);
        fuzz = 1.0;
        gloss = 0.06;
    } else if (material < 3.5) {
        vec3 q = p; q.y -= uHop;
        vec3 h = toHead(q);
        vec2 e = (vec2(abs(h.x), h.y) - vec2(0.245, 0.015)) / vec2(0.108, 0.140);
        float signX = h.x < 0.0 ? -1.0 : 1.0;
        vec2 iris = e - vec2(uLook.x * 0.20 * signX, -uLook.y * 0.16);
        color = mix(vec3(0.30, 0.13, 0.06), vec3(0.035, 0.02, 0.03), smoothstep(0.72, 0.50, length(iris)));
        color = mix(color, vec3(0.62, 0.30, 0.10), smoothstep(0.1, -0.7, e.y) * smoothstep(0.85, 0.5, length(iris)) * 0.6);
        gloss = 1.0;
        shininess = 120.0;
        // painted reflections stay visible in any light
        vec2 r = vec2(h.x < 0.0 ? -e.x : e.x, e.y);
        emission += vec3(0.95) * smoothstep(0.30, 0.20, length((r - vec2(-0.26, 0.42)) * vec2(1.0, 0.9)));
        emission += vec3(0.55) * smoothstep(0.15, 0.08, length(r - vec2(0.30, -0.38)));
        // the lid comes down from above, closed eyes are a soft curve
        float lid = 1.15 - 2.05 * uLid + 0.30 * uLid * (1.0 - e.x * e.x);
        float curve = -0.30 + 0.45 * e.x * e.x;
        float closed = smoothstep(0.85, 1.0, uLid);
        float covered = step(mix(lid, -2.0, closed), e.y);
        if (covered > 0.5) {
            vec3 skin = uRank > 4.5 ? vec3(1.00, 0.66, 0.16) : vec3(0.96, 0.40, 0.12);
            float line = max(
                closed * smoothstep(0.24, 0.13, abs(e.y - curve)),
                (1.0 - closed) * smoothstep(0.16, 0.05, abs(e.y - lid)));
            color = mix(skin * 0.92, vec3(0.20, 0.09, 0.08), line * step(abs(e.x), 0.92));
            emission = vec3(0.0);
            gloss = 0.05;
            fuzz = 0.7;
        }
    } else if (material < 4.5) {
        color = vec3(0.07, 0.04, 0.05); gloss = 0.7; shininess = 50.0;
    } else if (material < 5.5) {
        float knit = 0.5 + 0.5 * sin(p.y * 90.0 + 2.0 * sin(p.x * 60.0));
        color = mix(vec3(0.05, 0.52, 0.60), vec3(0.09, 0.66, 0.72), knit);
        fuzz = 0.5;
    } else if (material < 6.5) {
        color = vec3(0.94, 0.95, 0.98); gloss = 0.45; shininess = 60.0;
    } else if (material < 7.5) {
        color = vec3(0.13, 0.14, 0.22); gloss = 0.8; shininess = 80.0;
    } else {
        color = vec3(1.0, 0.78, 0.22); emission = vec3(0.75, 0.48, 0.08); gloss = 0.5;
    }

    float ndl = dot(n, light);
    float wrap = clamp((ndl + 0.30 * fuzz) / (1.0 + 0.30 * fuzz), 0.0, 1.0);
    float shadow = shadowAt(p + n * 0.02, light);
    float ao = occlusionAt(p, n);
    float facing = clamp(dot(n, v), 0.0, 1.0);
    float rim = pow(1.0 - facing, 3.0) * (found ? 1.0 : 0.25);
    vec3 halfway = normalize(light + v);

    vec3 lin = uLight * wrap * mix(0.22, 1.0, shadow) * 1.55;
    lin += uSky * (0.55 + 0.45 * n.y) * ao * 0.75;
    lin += vec3(1.0, 0.62, 0.42) * (0.5 - 0.5 * n.y) * ao * 0.28;
    vec3 shaded = color * lin;
    // light shining through the tips of the fur
    shaded += (color * 0.7 + uSky * 0.35) * rim * fuzz * (0.35 + 0.65 * ao) * 0.85;
    shaded += uLight * gloss * pow(clamp(dot(n, halfway), 0.0, 1.0), shininess) * shadow;
    shaded += uSky * gloss * rim * 0.35;
    shaded += emission;

    // soft highlights instead of clipping
    shaded = shaded * (1.0 + shaded * 0.18) / (1.0 + shaded * 0.52);
    shaded = pow(clamp(shaded, 0.0, 1.0), vec3(1.0 / 1.75));
    // premultiplied, on top of the shadow
    return vec4(shaded * cover, cover + ground.a * (1.0 - cover));
}

void main() {
    gl_FragColor = render((gl_FragCoord.xy * 2.0 - uResolution) / uResolution.y);
}
