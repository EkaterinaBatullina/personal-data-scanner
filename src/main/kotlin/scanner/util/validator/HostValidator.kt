package scanner.util.validator

import java.net.InetAddress

private const val IPV6_ADDRESS_SIZE_BYTES = 16
private const val IPV6_UNIQUE_LOCAL_MASK = 0xFE
private const val IPV6_UNIQUE_LOCAL_PREFIX = 0xFC

class HostValidator {

    fun validate(host: String) {
        val addresses = try {
            InetAddress.getAllByName(host)
        } catch (e: Exception) {
            throw IllegalArgumentException("Unable to resolve host", e)
        }

        if (addresses.isEmpty() || addresses.any { address ->
                address.isAnyLocalAddress ||
                        address.isLoopbackAddress ||
                        address.isLinkLocalAddress ||
                        address.isSiteLocalAddress ||
                        address.isMulticastAddress ||
                        isIpv6UniqueLocal(address)
            }) {
            throw IllegalArgumentException("Access to private or reserved IP addresses is forbidden")
        }
    }

    private fun isIpv6UniqueLocal(address: InetAddress): Boolean {
        val bytes = address.address
        /*
            Диапазон IPv6 fc00::/7 зарезервирован для локальных уникальных адресов
         */
        return bytes.size == IPV6_ADDRESS_SIZE_BYTES &&
                (bytes[0].toInt() and IPV6_UNIQUE_LOCAL_MASK) == IPV6_UNIQUE_LOCAL_PREFIX
    }
}