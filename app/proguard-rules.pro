# Keep sherpa-onnx JNI classes and fields looked up by native code via reflection
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclassmembers class com.k2fsa.sherpa.onnx.** { *; }
-keep class app.ridevox.assistant.voice.TinyAsrNative { *; }
-keep class app.ridevox.assistant.voice.TtsStreamCallback { *; }
-keep class app.ridevox.assistant.voice.TtsStreamCallback$Sink { *; }

# Keep OkHttp / Kotlin coroutines internals clean
-dontwarn okhttp3.**
-dontwarn okio.**
