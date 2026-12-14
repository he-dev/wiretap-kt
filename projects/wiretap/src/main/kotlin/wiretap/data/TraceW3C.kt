package wiretap.data

import java.security.SecureRandom
import java.util.HexFormat

class TraceW3C private constructor(val id: String, val spanId: String, val parentId: String?) {
    companion object {
        private val random = SecureRandom()

        fun create(traceId: String? = null, parentId: String? = null): TraceW3C {
            if (traceId != null) {
                validate(traceId, 32)
            }
            if (parentId != null) {
                validate(parentId, 16)
            }
            return TraceW3C(traceId ?: generate(16), generate(8), parentId)
        }

        private fun validate(id: String, size: Int) {
            require(id.length == size && id.all { it in '0'..'9' || it in 'a'..'f' } && id.any { it != '0' }) {
                "Expected a nonzero ID of $size lowercase hex digits"
            }
        }

        private fun generate(size: Int): String {
            val bytes = ByteArray(size)
            do {
                random.nextBytes(bytes)
            } while (bytes.all { it == 0.toByte() })
            return HexFormat.of().formatHex(bytes)
        }
    }
}
