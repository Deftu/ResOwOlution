#include "motion.h"

#include <array>
#include <cmath>

#include "resowolution_native.h"

namespace resowolution {


namespace {

using Matrix = std::array<double, 16>;

Matrix multiply(const Matrix& a, const Matrix& b) {
    Matrix r{};
    for (int col = 0; col < 4; col++) {
        for (int row = 0; row < 4; row++) {
            double sum = 0.0;
            for (int k = 0; k < 4; k++) {
                sum += a[k * 4 + row] * b[col * 4 + k];
            }
            r[col * 4 + row] = sum;
        }
    }
    return r;
}

bool invert(const Matrix& m, Matrix& out) {
    Matrix inv{};
    inv[0] = m[5] * m[10] * m[15] - m[5] * m[11] * m[14] - m[9] * m[6] * m[15] + m[9] * m[7] * m[14] + m[13] * m[6] * m[11] - m[13] * m[7] * m[10];
    inv[4] = -m[4] * m[10] * m[15] + m[4] * m[11] * m[14] + m[8] * m[6] * m[15] - m[8] * m[7] * m[14] - m[12] * m[6] * m[11] + m[12] * m[7] * m[10];
    inv[8] = m[4] * m[9] * m[15] - m[4] * m[11] * m[13] - m[8] * m[5] * m[15] + m[8] * m[7] * m[13] + m[12] * m[5] * m[11] - m[12] * m[7] * m[9];
    inv[12] = -m[4] * m[9] * m[14] + m[4] * m[10] * m[13] + m[8] * m[5] * m[14] - m[8] * m[6] * m[13] - m[12] * m[5] * m[10] + m[12] * m[6] * m[9];
    inv[1] = -m[1] * m[10] * m[15] + m[1] * m[11] * m[14] + m[9] * m[2] * m[15] - m[9] * m[3] * m[14] - m[13] * m[2] * m[11] + m[13] * m[3] * m[10];
    inv[5] = m[0] * m[10] * m[15] - m[0] * m[11] * m[14] - m[8] * m[2] * m[15] + m[8] * m[3] * m[14] + m[12] * m[2] * m[11] - m[12] * m[3] * m[10];
    inv[9] = -m[0] * m[9] * m[15] + m[0] * m[11] * m[13] + m[8] * m[1] * m[15] - m[8] * m[3] * m[13] - m[12] * m[1] * m[11] + m[12] * m[3] * m[9];
    inv[13] = m[0] * m[9] * m[14] - m[0] * m[10] * m[13] - m[8] * m[1] * m[14] + m[8] * m[2] * m[13] + m[12] * m[1] * m[10] - m[12] * m[2] * m[9];
    inv[2] = m[1] * m[6] * m[15] - m[1] * m[7] * m[14] - m[5] * m[2] * m[15] + m[5] * m[3] * m[14] + m[13] * m[2] * m[7] - m[13] * m[3] * m[6];
    inv[6] = -m[0] * m[6] * m[15] + m[0] * m[7] * m[14] + m[4] * m[2] * m[15] - m[4] * m[3] * m[14] - m[12] * m[2] * m[7] + m[12] * m[3] * m[6];
    inv[10] = m[0] * m[5] * m[15] - m[0] * m[7] * m[13] - m[4] * m[1] * m[15] + m[4] * m[3] * m[13] + m[12] * m[1] * m[7] - m[12] * m[3] * m[5];
    inv[14] = -m[0] * m[5] * m[14] + m[0] * m[6] * m[13] + m[4] * m[1] * m[14] - m[4] * m[2] * m[13] - m[12] * m[1] * m[6] + m[12] * m[2] * m[5];
    inv[3] = -m[1] * m[6] * m[11] + m[1] * m[7] * m[10] + m[5] * m[2] * m[11] - m[5] * m[3] * m[10] - m[9] * m[2] * m[7] + m[9] * m[3] * m[6];
    inv[7] = m[0] * m[6] * m[11] - m[0] * m[7] * m[10] - m[4] * m[2] * m[11] + m[4] * m[3] * m[10] + m[8] * m[2] * m[7] - m[8] * m[3] * m[6];
    inv[11] = -m[0] * m[5] * m[11] + m[0] * m[7] * m[9] + m[4] * m[1] * m[11] - m[4] * m[3] * m[9] - m[8] * m[1] * m[7] + m[8] * m[3] * m[5];
    inv[15] = m[0] * m[5] * m[10] - m[0] * m[6] * m[9] - m[4] * m[1] * m[10] + m[4] * m[2] * m[9] + m[8] * m[1] * m[6] - m[8] * m[2] * m[5];

    double determinant = m[0] * inv[0] + m[1] * inv[4] + m[2] * inv[8] + m[3] * inv[12];
    if (!std::isfinite(determinant) || determinant == 0.0) {
        return false;
    }
    for (int i = 0; i < 16; i++) {
        out[i] = inv[i] / determinant;
    }
    return true;
}

Matrix readMatrix(const float* values) {
    Matrix m{};
    for (int i = 0; i < 16; i++) {
        m[i] = values[i];
    }
    return m;
}

void writeMatrix(const Matrix& m, float* out) {
    for (int i = 0; i < 16; i++) {
        out[i] = static_cast<float>(m[i]);
    }
}

}

namespace detail {

MotionTransform motionTransform(const float* params, uint32_t renderWidth, uint32_t renderHeight, bool reset) {
    MotionTransform result{};
    Matrix currentInverse{};
    if (reset || renderWidth == 0 || renderHeight == 0 || !invert(readMatrix(params + RESOWOLUTION_PARAM_VIEW_PROJ), currentInverse)) {
        return result;
    }

    const double width = renderWidth;
    const double height = renderHeight;
    const double jitterX = params[RESOWOLUTION_PARAM_JITTER_X];
    const double jitterY = params[RESOWOLUTION_PARAM_JITTER_Y];

    Matrix pixelToNdc{};
    pixelToNdc[0] = 2.0 / width;
    pixelToNdc[5] = 2.0 / height;
    pixelToNdc[10] = 1.0;
    pixelToNdc[12] = -1.0 - 2.0 * jitterX / width;
    pixelToNdc[13] = -1.0 - 2.0 * jitterY / height;
    pixelToNdc[15] = 1.0;

    Matrix clipToPixel{};
    clipToPixel[0] = 0.5 * width;
    clipToPixel[5] = 0.5 * height;
    clipToPixel[10] = 1.0;
    clipToPixel[12] = 0.5 * width + jitterX;
    clipToPixel[13] = 0.5 * height + jitterY;
    clipToPixel[15] = 1.0;

    Matrix dropTranslation{};
    dropTranslation[0] = 1.0;
    dropTranslation[5] = 1.0;
    dropTranslation[10] = 1.0;

    const Matrix previous = multiply(clipToPixel, readMatrix(params + RESOWOLUTION_PARAM_PREV_VIEW_PROJ));
    const Matrix unproject = multiply(currentInverse, pixelToNdc);
    writeMatrix(multiply(previous, unproject), result.reproject);
    writeMatrix(multiply(previous, multiply(dropTranslation, unproject)), result.reprojectSky);
    return result;
}

int objectMotionMode(VkFormat format) {
    switch (format) {
        case VK_FORMAT_R16G16B16A16_SFLOAT:
            return objectMotionFloat;
        case VK_FORMAT_R8G8B8A8_UNORM:
            return objectMotionPacked;
        default:
            return objectMotionNone;
    }
}

}

}
