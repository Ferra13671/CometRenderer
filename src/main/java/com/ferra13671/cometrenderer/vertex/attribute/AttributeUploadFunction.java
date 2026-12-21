package com.ferra13671.cometrenderer.vertex.attribute;

import org.apiguardian.api.API;

@API(status = API.Status.MAINTAINED, since = "3.1")
public interface AttributeUploadFunction<T> {

    void upload(long pointer, T[] data);
}
