package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

// Reusable scratch arrays for HSV color blending; avoids per-pair allocations.
internal val hsvScratchA = ThreadLocal.withInitial { FloatArray(3) }
internal val hsvScratchB = ThreadLocal.withInitial { FloatArray(3) }

internal const val AGSL_SHADER = """
    uniform shader inputShader;
    uniform float threshold;
    uniform float refractionStrength;
    uniform float3 lightDir;
    uniform float3 lightColor;
    uniform float specularIntensity;
    uniform float specularPower;
    uniform float sampleStep;
    uniform float slopeScale;

    half4 main(float2 coord) {
        half4 color = inputShader.eval(coord);
        
        if (color.a < threshold) {
            return half4(0.0);
        }
        
        // Liquid Color Normalization (Metaball Color Blending)
        // Decode pre-multiplied additive colors resulting from BlendMode.Plus
        float3 fluidColor = color.rgb / max(color.a, 0.0001);
        color.rgb = clamp(fluidColor, 0.0, 1.0);
        
        float delta = sampleStep;
        float a_left  = inputShader.eval(coord + float2(-delta, 0.0)).a;
        float a_right = inputShader.eval(coord + float2(delta, 0.0)).a;
        float a_up    = inputShader.eval(coord + float2(0.0, -delta)).a;
        float a_down  = inputShader.eval(coord + float2(0.0, delta)).a;
        
        float3 normal = normalize(float3((a_left - a_right) * slopeScale, (a_up - a_down) * slopeScale, 0.15));
        
        float2 refractedCoord = coord + normal.xy * refractionStrength;
        half4 refractedColor = inputShader.eval(refractedCoord);
        
        float3 N = normal;
        float3 L = normalize(lightDir);
        float3 V = float3(0.0, 0.0, 1.0);
        
        float diffuse = max(dot(N, L), 0.0);
        
        float3 H = normalize(L + V);
        float specular = pow(max(dot(N, H), 0.0), specularPower) * specularIntensity;
        
        float edgeGlow = smoothstep(threshold + 0.12, threshold, color.a);
        
        float3 baseColor = mix(color.rgb, refractedColor.rgb, 0.25);
        
        float3 finalColor = baseColor * (0.8 + 0.45 * diffuse) + lightColor * specular + baseColor * edgeGlow * 0.35;
        
        float finalAlpha = smoothstep(threshold, threshold + 0.02, color.a);
        
        // AGSL expects premultiplied output; otherwise blob edges are jagged
        return half4(clamp(finalColor, 0.0, 1.0) * finalAlpha, finalAlpha);
    }
"""

internal fun blendColorsHSV(color1: Color, color2: Color, fraction: Float): Color {
    return lerpColorHSV(color1, color2, fraction)
}

internal fun lerpColorHSV(color1: Color, color2: Color, fraction: Float): Color {
    val hsv1 = hsvScratchA.get()!!
    val hsv2 = hsvScratchB.get()!!
    android.graphics.Color.colorToHSV(color1.toArgb(), hsv1)
    android.graphics.Color.colorToHSV(color2.toArgb(), hsv2)
    
    val h = LavaPhysicsMath.interpolateHue(hsv1[0], hsv2[0], fraction)
    val s = hsv1[1] + (hsv2[1] - hsv1[1]) * fraction
    val v = hsv1[2] + (hsv2[2] - hsv1[2]) * fraction
    val a = color1.alpha + (color2.alpha - color1.alpha) * fraction

    // Reuse hsv1 as scratch for HSVToColor (avoids per-call FloatArray allocation).
    hsv1[0] = h
    hsv1[1] = s
    hsv1[2] = v
    val blendedInt = android.graphics.Color.HSVToColor((a * 255).toInt(), hsv1)
    return Color(blendedInt)
}
