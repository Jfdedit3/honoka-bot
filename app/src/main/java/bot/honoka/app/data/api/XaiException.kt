package bot.honoka.app.data.api

sealed class XaiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Http(val code: Int, val serverMessage: String?) : XaiException("http $code")
    class Network(cause: Throwable) : XaiException("network", cause)
    class Timeout(cause: Throwable) : XaiException("timeout", cause)
    class Tls(cause: Throwable) : XaiException("tls", cause)
    class Empty : XaiException("empty")
    class BadResponse : XaiException("bad-response")
    class Interrupted(cause: Throwable) : XaiException("interrupted", cause)
}
