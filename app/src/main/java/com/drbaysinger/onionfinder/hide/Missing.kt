package com.drbaysinger.onionfinder.hide

/** What the person still has to do before something can be hidden, in the order of the steps on the screen. */
enum class Missing {
    TEXT,
    RIGHT_ADDRESS,
    PAGE,

    /** The chosen way is only for an address. */
    ADDRESS,
    ELEMENT,

    /** The chosen element already does something on a tap. */
    FREE_ELEMENT,
    IMAGE,
    ZONE,
}

fun missing(secret: Secret, hasPage: Boolean, method: HideMethod, element: PageElement?, hasImage: Boolean, zone: Zone?): Missing? = when {
    secret.text.isEmpty() -> Missing.TEXT
    secret.wrong != null -> Missing.RIGHT_ADDRESS
    !hasPage -> Missing.PAGE
    method.onlyAddress && secret.link == null -> Missing.ADDRESS
    method == HideMethod.DATA || method == HideMethod.ONCLICK -> when {
        element == null -> Missing.ELEMENT
        method == HideMethod.ONCLICK && element.hasClick -> Missing.FREE_ELEMENT
        else -> null
    }
    method == HideMethod.AREA -> if (!hasImage) Missing.IMAGE else if (zone == null) Missing.ZONE else null
    else -> null
}
