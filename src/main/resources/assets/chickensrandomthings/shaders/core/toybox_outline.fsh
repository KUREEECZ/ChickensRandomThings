#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform vec4 FloorRect;
uniform vec4 FloorUVRect;
in vec2 texCoord;
in vec4 vertexColor;
in vec2 screenUV;
out vec4 fragColor;
void main() {
    if(texture(Sampler0,texCoord).a<0.1) discard;
    // Opaque passes draw the border. The inner pass reveals the authored floor.
    if(vertexColor.a<0.75) {
        vec2 floorUV=(screenUV-FloorRect.xy)/FloorRect.zw;
        vec2 artUV=FloorUVRect.xy+floorUV*FloorUVRect.zw;
        fragColor=texture(Sampler1,artUV)*ColorModulator;
    } else fragColor=vertexColor*ColorModulator;
}
