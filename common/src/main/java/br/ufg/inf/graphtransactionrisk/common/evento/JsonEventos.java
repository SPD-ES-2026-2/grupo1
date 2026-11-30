package br.ufg.inf.graphtransactionrisk.common.evento;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.Instant;

/** Serialização dos eventos em JSON (Gson), com datas em ISO-8601 UTC. */
public final class JsonEventos {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Instant.class, new AdaptadorInstant().nullSafe())
            // números inteiros voltam como Long (e não Double) ao ler Map<String, Object>
            .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
            .disableHtmlEscaping()
            .create();

    private JsonEventos() {
    }

    public static String paraJson(CrudOperation evento) {
        return GSON.toJson(evento);
    }

    public static CrudOperation deJson(String json) {
        return GSON.fromJson(json, CrudOperation.class);
    }

    private static final class AdaptadorInstant extends TypeAdapter<Instant> {
        @Override
        public void write(JsonWriter out, Instant valor) throws IOException {
            out.value(valor.toString());
        }

        @Override
        public Instant read(JsonReader in) throws IOException {
            return Instant.parse(in.nextString());
        }
    }
}