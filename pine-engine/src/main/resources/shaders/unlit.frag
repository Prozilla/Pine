#version 410 core

const float SIGNED_DISTANCE_FIELD_EDGE = 128.0 / 255.0;
const float SIGNED_DISTANCE_FIELD_UNIT = 16.0 / 255.0;
const float MINIMUM_EDGE_SOFTNESS = 0.0001;
const float TEXT_BLEND_GAMMA = 1.8;

in vec4 fColor;
in vec2 fTexCoords;
flat in float fTexId;
flat in int fTextureType;

uniform sampler2D uTexture;
#if PLATFORM != MACOS
    uniform sampler2DArray uTextureArray;
#endif

layout(location = 0, index = 0) out vec4 color;
layout(location = 0, index = 1) out vec4 blendMask;

vec4 sampleTexture(vec2 uv) {
    if ((fTextureType & 1) != 0) {
        #if PLATFORM != MACOS
            return texture(uTextureArray, vec3(uv, round(fTexId)));
        #else
            return vec4(1, 0, 1, 1);
        #endif
    }
    return texture(uTexture, uv);
}

vec2 getTextureSize() {
    if ((fTextureType & 1) != 0) {
        #if PLATFORM != MACOS
            return vec2(textureSize(uTextureArray, 0).xy);
        #else
            return vec2(1.0);
        #endif
    }
    return vec2(textureSize(uTexture, 0));
}

float computeSignedDistanceCoverage(float edgeDistance, float softness) {
    return smoothstep(SIGNED_DISTANCE_FIELD_EDGE - softness, SIGNED_DISTANCE_FIELD_EDGE + softness, edgeDistance);
}

vec4 decodeSignedDistanceField(vec4 texel) {
    vec2 dTexX = dFdx(fTexCoords);
    vec2 dTexY = dFdy(fTexCoords);
    vec2 texSize = getTextureSize();
    float texelsPerPixel = max(0.5 * (length(dTexX * texSize) + length(dTexY * texSize)), 0.0001);
    float softness = max(texelsPerPixel * SIGNED_DISTANCE_FIELD_UNIT * 0.5, MINIMUM_EDGE_SOFTNESS);

    float coverage;
    if (texelsPerPixel > 1.0) {
        float subSoftness = max(softness * 0.5, MINIMUM_EDGE_SOFTNESS);
        vec2 offsetA = dTexX * 0.125 + dTexY * 0.375;
        vec2 offsetB = dTexX * 0.375 - dTexY * 0.125;
        coverage = 0.25 * (
            computeSignedDistanceCoverage(sampleTexture(fTexCoords + offsetA).a, subSoftness) +
            computeSignedDistanceCoverage(sampleTexture(fTexCoords - offsetA).a, subSoftness) +
            computeSignedDistanceCoverage(sampleTexture(fTexCoords + offsetB).a, subSoftness) +
            computeSignedDistanceCoverage(sampleTexture(fTexCoords - offsetB).a, subSoftness)
        );
    } else {
        coverage = computeSignedDistanceCoverage(texel.a, softness);
    }

    return vec4(texel.rgb, coverage);
}

vec3 sampleSubpixelCoverage() {
    float subpixelStep = 1.0 / getTextureSize().x;
    float r = sampleTexture(fTexCoords - vec2(subpixelStep, 0.0)).a;
    float g = sampleTexture(fTexCoords).a;
    float b = sampleTexture(fTexCoords + vec2(subpixelStep, 0.0)).a;
    return vec3(r, g, b);
}

vec3 correctTextGamma(vec3 coverage, vec3 textColor) {
    float luminance = dot(textColor, vec3(0.299, 0.587, 0.114));
    vec3 lightOnDark = pow(coverage, vec3(1.0 / TEXT_BLEND_GAMMA));
    vec3 darkOnLight = vec3(1.0) - pow(vec3(1.0) - coverage, vec3(1.0 / TEXT_BLEND_GAMMA));
    return mix(darkOnLight, lightOnDark, luminance);
}

void main() {
    if (fTexId >= 0) {
        if ((fTextureType & 4) != 0) {
            vec3 coverage = correctTextGamma(sampleSubpixelCoverage(), fColor.rgb);
            vec3 mask = coverage * fColor.a;
            float maxMask = max(mask.r, max(mask.g, mask.b));
            if (maxMask <= 0.0) {
                discard;
            }
            color = vec4(fColor.rgb * mask, maxMask);
            blendMask = vec4(mask, maxMask);
            return;
        }

        vec4 textureColor = sampleTexture(fTexCoords);

        if ((fTextureType & 2) != 0) {
            textureColor = decodeSignedDistanceField(textureColor);
        }

        vec4 outColor = fColor * textureColor;
        if (outColor.a <= 0.0) {
            discard;
        }
        color = vec4(outColor.rgb * outColor.a, outColor.a);
        blendMask = vec4(outColor.a);
    } else {
        if (fColor.a <= 0.0) {
            discard;
        }
        color = vec4(fColor.rgb * fColor.a, fColor.a);
        blendMask = vec4(fColor.a);
    }
}
