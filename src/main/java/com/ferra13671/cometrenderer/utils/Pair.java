package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;

@API(status = API.Status.INTERNAL, since = "3.0")
public record Pair<A, B>(A left, B right) {
}
