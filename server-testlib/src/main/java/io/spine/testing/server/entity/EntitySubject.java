/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.testing.server.entity;

import com.google.common.truth.BooleanSubject;
import com.google.common.truth.FailureMetadata;
import com.google.common.truth.Subject;
import com.google.common.truth.extensions.proto.ProtoSubject;
import com.google.protobuf.Empty;
import io.spine.annotation.VisibleForTesting;
import io.spine.core.Version;
import io.spine.server.entity.Entity;
import io.spine.server.entity.LifecycleFlags;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.truth.Fact.simpleFact;
import static com.google.common.truth.Truth.assertAbout;
import static com.google.common.truth.extensions.proto.ProtoTruth.protos;
import static io.spine.testing.server.entity.EntityVersionSubject.assertEntityVersion;

/**
 * Assertions for entities.
 */
public final class EntitySubject extends Subject {

    @VisibleForTesting
    static final String ENTITY_SHOULD_EXIST = "entity should exist";

    private final @Nullable Entity<?, ?> actual;

    private EntitySubject(FailureMetadata metadata, @Nullable Entity<?, ?> actual) {
        super(metadata, actual);
        this.actual = actual;
    }

    /**
     * Creates a subject for asserting the passed Projection instance.
     */
    public static <E extends Entity<?, ?>>
    EntitySubject assertEntity(@Nullable E entity) {
        return assertAbout(entities()).that(entity);
    }

    /**
     * Verifies if the entity exists.
     */
    public void exists() {
        isNotNull();
    }

    /**
     * Verifies if the entity does not exist.
     */
    public void doesNotExist() {
        isNull();
    }

    /**
     * Obtains the subject for the {@code archived} flag.
     */
    public BooleanSubject archivedFlag() {
        if (actual() == null) {
            shouldExistButDoesNot();
            return ignoreCheck().that(false);
        } else {
            return check("flags().getArchived()").that(flags().getArchived());
        }
    }

    /**
     * Obtains the subject for the {@code deleted} flag.
     */
    public BooleanSubject deletedFlag() {
        if (actual() == null) {
            shouldExistButDoesNot();
            return ignoreCheck().that(false);
        } else {
            return check("flags().getDeleted()").that(flags().getDeleted());
        }
    }

    private LifecycleFlags flags() {
        var actual = actual();
        checkNotNull(actual);
        return actual.lifecycleFlags();
    }

    /**
     * Obtains the subject for the entity version.
     */
    public EntityVersionSubject version() {
        if (actual() == null) {
            shouldExistButDoesNot();
            return assertEntityVersion(Version.getDefaultInstance());
        } else {
            return assertEntityVersion(actual().version());
        }
    }

    /**
     * Obtains the subject for the state of the entity.
     */
    public ProtoSubject hasStateThat() {
        var entity = actual();
        if (entity == null) {
            shouldExistButDoesNot();
            return ignoreCheck().about(protos())
                                .that(Empty.getDefaultInstance());
        } else {
            return check("state()").about(protos())
                                   .that(entity.state());
        }
    }

    /**
     * Obtains the entity under verification.
     */
    public @Nullable Entity<?, ?> actual() {
        return actual;
    }

    private void shouldExistButDoesNot() {
        failWithoutActual(simpleFact(ENTITY_SHOULD_EXIST));
    }

    static
    Subject.Factory<EntitySubject, Entity<?, ?>> entities() {
        return EntitySubject::new;
    }
}
