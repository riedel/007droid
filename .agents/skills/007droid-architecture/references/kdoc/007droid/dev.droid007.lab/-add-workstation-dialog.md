//[007droid](../../index.md)/[dev.droid007.lab](index.md)/[AddWorkstationDialog](-add-workstation-dialog.md)

# AddWorkstationDialog

[release]\

@[Composable](https://developer.android.com/reference/kotlin/androidx/compose/runtime/Composable.html)

internal fun [AddWorkstationDialog](-add-workstation-dialog.md)(onDismiss: () -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html), onSave: ([String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html)) -&gt; [Unit](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-unit/index.html), discoverHostKey: suspend ([String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html), [Int](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-int/index.html)) -&gt; [String](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-string/index.html) = { host, port -&gt;
        HostKeyDiscovery.discover(host, port)
    })

Collects workstation details and treats a discovered host key as untrusted until independently confirmed.

Dismissing the form cancels any in-flight discovery.