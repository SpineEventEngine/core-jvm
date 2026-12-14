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

package io.spine.server.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.spine.server.BoundedContextBuilder
import io.spine.server.aggregate.model.AggregateClass.asAggregateClass
import io.spine.server.application
import io.spine.server.command.model.AssigneeClass.asCommandAssigneeClass
import io.spine.server.command.model.CommanderClass.asCommanderClass
import io.spine.server.entity.given.Given
import io.spine.server.entity.model.EntityClass.asEntityClass
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.server.model.given.receptor.AbstractReactingBaseProcess
import io.spine.server.model.given.receptor.AbstractReactorInheritingProcess
import io.spine.server.model.given.receptor.AbstractReactorOverridingProcess
import io.spine.server.model.given.receptor.AnnotatedContractAssignee
import io.spine.server.model.given.receptor.AssigneeContract
import io.spine.server.model.given.receptor.AssigningAggregate
import io.spine.server.model.given.receptor.AssigningCommander
import io.spine.server.model.given.receptor.AssigningReactor
import io.spine.server.model.given.receptor.BoundContractAssignee
import io.spine.server.model.given.receptor.BroadReactingBaseProcess
import io.spine.server.model.given.receptor.CommandingSubscriber
import io.spine.server.model.given.receptor.CrossPackageReactingProcess
import io.spine.server.model.given.receptor.DollarNamedReactorProcess
import io.spine.server.model.given.receptor.DollarReactorWideningProcess
import io.spine.server.model.given.receptor.GenericMixinProcess
import io.spine.server.model.given.receptor.GenericReactorOverridingProcess
import io.spine.server.model.given.receptor.JavaMixinProcess
import io.spine.server.model.given.receptor.MixinInheritingProcess
import io.spine.server.model.given.receptor.NarrowReactingProcess
import io.spine.server.model.given.receptor.PrivateReactorBaseProcess
import io.spine.server.model.given.receptor.PrivateReactorShadowingProcess
import io.spine.server.model.given.receptor.Reacting
import io.spine.server.model.given.receptor.ReactingBaseProcess
import io.spine.server.model.given.receptor.ReactingCommander
import io.spine.server.model.given.receptor.ReactingGetterProcess
import io.spine.server.model.given.receptor.ReactingMixin
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.model.given.receptor.ReactingProjection
import io.spine.server.model.given.receptor.ReactorInheritingProcess
import io.spine.server.model.given.receptor.ReactorOverridingProcess
import io.spine.server.model.given.receptor.ReactorWideningProcess
import io.spine.server.model.given.receptor.SeveralReceptorsBaseProcess
import io.spine.server.model.given.receptor.SeveralReceptorsInheritingProcess
import io.spine.server.model.given.receptor.SeveralReceptorsProcess
import io.spine.server.model.given.receptor.SingleAssignee
import io.spine.server.model.given.receptor.StaticReactingProcess
import io.spine.server.model.given.receptor.StaticReactor
import io.spine.server.model.given.receptor.StaticSubscribingProcess
import io.spine.server.model.given.receptor.SubscriberInheritingProcess
import io.spine.server.model.given.receptor.SubscribersOnlyProcess
import io.spine.server.model.given.receptor.SubscribingAggregate
import io.spine.server.model.given.receptor.SubscribingAssignee
import io.spine.server.model.given.receptor.SubscribingBaseProcess
import io.spine.server.model.given.receptor.SubscribingMixin
import io.spine.server.model.given.receptor.SubscribingMixinProcess
import io.spine.server.model.given.receptor.SubscribingProcess
import io.spine.server.model.given.receptor.SubscribingProcessRepository
import io.spine.server.model.given.receptor.SubscribingSetterProjection
import io.spine.server.model.given.receptor.SyntheticReactingProcess
import io.spine.server.model.given.receptor.SyntheticReactorOverridingProcess
import io.spine.server.model.given.receptor.SyntheticSubscribingProcess
import io.spine.server.model.given.receptor.WidenedPackageReactorProcess
import io.spine.server.model.given.receptor.other.PackagePrivateReactors
import io.spine.server.model.given.receptor.other.ReactingJavaMixin
import io.spine.server.model.given.receptor.other.StaticReactingJavaProcess
import io.spine.server.procman.given.dispatch.PmDispatcher
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass
import io.spine.server.projection.model.ProjectionClass.asProjectionClass
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.server.type.CommandClass
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.test.aggregate.command.AggCreateProject
import io.spine.test.procman.command.PmCreateProject
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import io.spine.test.procman.event.pmProjectCreated
import io.spine.test.procman.projectId
import io.spine.testing.server.TestEventFactory
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The check of receptor placement should")
internal class ReceptorPlacementSpec {

    @Test
    fun `reject '@Subscribe' in a process manager, naming the class and the method`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SubscribingProcess::class.java)
        }

        val process = SubscribingProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$process.on(PmTaskAdded)` is annotated with `@Subscribe`," +
                " but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `reject '@Subscribe' in a process manager on a function hidden from Java`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SyntheticSubscribingProcess::class.java)
        }

        val process = SyntheticSubscribingProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$process.on(PmTaskAdded)` is annotated with `@Subscribe`," +
                " but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `reject '@Subscribe' in an aggregate`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asAggregateClass(SubscribingAggregate::class.java)
        }

        val aggregate = SubscribingAggregate::class.java.name
        error.message shouldBe "The aggregate class `$aggregate` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$aggregate.on(PmProjectCreated)` is annotated with" +
                " `@Subscribe`, but aggregates do not subscribe to events." +
                " Please use `@React` to handle events in an aggregate."
    }

    @Test
    fun `reject '@React' in a projection`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProjectionClass(ReactingProjection::class.java)
        }

        val projection = ReactingProjection::class.java.name
        error.message shouldBe "The projection class `$projection` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$projection.on(PmProjectCreated)` is annotated with" +
                " `@React`, but projections do not react to events." +
                " Please use `@Subscribe` to handle events in a projection."
    }

    @Test
    fun `reject '@Assign' in an event reactor`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asReactorClass(AssigningReactor::class.java)
        }

        val reactor = AssigningReactor::class.java.name
        error.message shouldBe "The event reactor class `$reactor` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$reactor.handle(PmCreateProject)` is annotated with" +
                " `@Assign`, but event reactors are not command assignees."
    }

    @Test
    fun `reject '@Command' in a subscriber`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asEventSubscriberClass(CommandingSubscriber::class.java)
        }

        val subscriber = CommandingSubscriber::class.java.name
        error.message shouldBe "The subscriber class `$subscriber` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$subscriber.on(PmProjectCreated)` is annotated with" +
                " `@Command`, but subscribers do not generate commands."
    }

    @Test
    fun `reject '@Subscribe' in an assignee`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asCommandAssigneeClass(SubscribingAssignee::class.java)
        }

        val assignee = SubscribingAssignee::class.java.name
        error.message shouldBe "The assignee class `$assignee` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$assignee.on(PmProjectCreated)` is annotated with" +
                " `@Subscribe`, but assignees do not subscribe to events."
    }

    @Test
    fun `reject '@React' in a commander`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asCommanderClass(ReactingCommander::class.java)
        }

        val commander = ReactingCommander::class.java.name
        error.message shouldBe "The commander class `$commander` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$commander.on(PmProjectCreated)` is annotated with" +
                " `@React`, but commanders do not react to events." +
                " Please use `@Command` to handle events in a commander."
    }

    @Test
    fun `reject '@Assign' in a commander`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asCommanderClass(AssigningCommander::class.java)
        }

        val commander = AssigningCommander::class.java.name
        error.message shouldBe "The commander class `$commander` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$commander.handle(PmCreateProject)` is annotated with" +
                " `@Assign`, but commanders are not command assignees." +
                " Please use `@Command` to handle commands in a commander."
    }

    @Test
    fun `list every misplaced method in order, whatever its visibility`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SubscribersOnlyProcess::class.java)
        }

        val process = SubscribersOnlyProcess::class.java.name
        val reason = "is annotated with `@Subscribe`, but process managers do not" +
                " subscribe to events. Please use `@React` to handle events in a process manager."
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - The function `$process.on(PmProjectCreated)` $reason" +
                "\n - The function `$process.on(PmTaskAdded)` $reason"
    }

    @Test
    fun `reject a receptor which the class does not support, declared in a superclass`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SubscriberInheritingProcess::class.java)
        }

        val process = SubscriberInheritingProcess::class.java.name
        val superclass = SubscribingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@Subscribe`, but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `reject a receptor inherited from a superclass`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(ReactorInheritingProcess::class.java)
        }

        val process = ReactorInheritingProcess::class.java.name
        val superclass = ReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is declared in a supertype of `$process`, and only" +
                " the receptors declared in the class itself are called. Override the function" +
                " in `$process`, or move it there if it cannot be overridden, and annotate" +
                " it with `@React`."
    }

    @Test
    fun `reject a receptor of an abstract class, even if the class overrides it`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(AbstractReactorOverridingProcess::class.java)
        }

        val process = AbstractReactorOverridingProcess::class.java.name
        val superclass = AbstractReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - The function `$superclass.on(PmProjectCreated)` is annotated with" +
                " `@React`, but it is declared in the abstract class `$superclass`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the function, mark it with `@ContractFor(handler = React::class)` instead of" +
                " `@React` and annotate the overrides with `@React`." +
                "\n - ${inAbstractClass("$superclass.on(PmProjectStarted)", superclass)}" +
                "\n - ${inAbstractClass("$superclass.on(PmTaskAdded)", superclass)}"
    }

    @Test
    fun `reject a receptor of an abstract class which the class does not override`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(AbstractReactorInheritingProcess::class.java)
        }

        val process = AbstractReactorInheritingProcess::class.java.name
        val superclass = AbstractReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - ${inAbstractClass("$superclass.on(PmProjectCreated)", superclass)}" +
                "\n - ${inAbstractClass("$superclass.on(PmProjectStarted)", superclass)}" +
                "\n - ${inAbstractClass("$superclass.on(PmTaskAdded)", superclass)}"
    }

    @Test
    fun `reject the receptors of an abstract class, when building its own model`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(AbstractReactingBaseProcess::class.java)
        }

        val process = AbstractReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - ${inAbstractClass("$process.on(PmProjectCreated)", process)}" +
                "\n - ${inAbstractClass("$process.on(PmProjectStarted)", process)}" +
                "\n - ${inAbstractClass("$process.on(PmTaskAdded)", process)}"
    }

    @Test
    fun `reject a receptor annotation on a contract, even if the class overrides it`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asCommandAssigneeClass(AnnotatedContractAssignee::class.java)
        }

        val assignee = AnnotatedContractAssignee::class.java.name
        val superclass = AssigneeContract::class.java.name
        error.message shouldBe "The assignee class `$assignee` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.handle(PmCreateProject)` is annotated with" +
                " `@Assign`, but it is declared in the abstract class `$superclass`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the function, mark it with `@ContractFor(handler = Assign::class)` instead of" +
                " `@Assign` and annotate the overrides with `@Assign`."
    }

    @Test
    fun `accept a receptor which overrides a generic receptor of a superclass`() {
        val processClass = asProcessManagerClass(GenericReactorOverridingProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `accept a receptor which overrides an inherited one with the same annotation`() {
        val processClass = asProcessManagerClass(ReactorOverridingProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `accept a receptor which implements a generic contract`() {
        val assigneeClass = asCommandAssigneeClass(SingleAssignee::class.java)

        assigneeClass.commands() shouldBe setOf(CommandClass.from(PmCreateProject::class.java))
    }

    @Test
    fun `accept a receptor which implements a generic contract bound by a superclass`() {
        val assigneeClass = asCommandAssigneeClass(BoundContractAssignee::class.java)

        assigneeClass.commands() shouldBe setOf(CommandClass.from(PmCreateProject::class.java))
    }

    @Test
    fun `accept a 'public' override of an 'internal' receptor`() {
        val processClass = asProcessManagerClass(ReactorWideningProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `accept a 'public' override of an 'internal' receptor whose name has a dollar sign`() {
        val processClass = asProcessManagerClass(DollarReactorWideningProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `call a receptor hidden from Java`() {
        val projectId = projectId { id = "synthetic" }
        val process = Given.processManagerOfClass(SyntheticReactingProcess::class.java)
            .withId(projectId)
            .build()
        val event = TestEventFactory.newInstance(projectId, javaClass)
            .createEvent(pmProjectCreated { this.projectId = projectId })

        PmDispatcher.dispatch(process, EventEnvelope.of(event))

        process.state().id shouldBe projectId
    }

    @Test
    fun `accept an override hidden from Java`() {
        val processClass = asProcessManagerClass(SyntheticReactorOverridingProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `reject a receptor whose name differs from an inherited one only after a dollar sign`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(DollarNamedReactorProcess::class.java)
        }

        val process = DollarNamedReactorProcess::class.java.name
        val superclass = ReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is declared in a supertype of `$process`, and only" +
                " the receptors declared in the class itself are called. Override the function" +
                " in `$process`, or move it there if it cannot be overridden, and annotate" +
                " it with `@React`."
    }

    @Test
    fun `reject a package-private receptor of a superclass from another package`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(CrossPackageReactingProcess::class.java)
        }

        val process = CrossPackageReactingProcess::class.java.name
        val superclass = PackagePrivateReactors.ReactingBase::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The method `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is declared in a supertype of `$process`, and only" +
                " the receptors declared in the class itself are called. Override the method" +
                " in `$process`, or move it there if it cannot be overridden, and annotate" +
                " it with `@React`."
    }

    @Test
    fun `accept an override of a package-private receptor made 'public' in its package`() {
        val processClass = asProcessManagerClass(WidenedPackageReactorProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectStarted::class.java)).shouldBeTrue()
    }

    @Test
    fun `reject a 'private' receptor of a superclass, even if the class declares its own`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(PrivateReactorShadowingProcess::class.java)
        }

        val process = PrivateReactorShadowingProcess::class.java.name
        val superclass = PrivateReactorBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is declared in a supertype of `$process`, and only" +
                " the receptors declared in the class itself are called. Override the function" +
                " in `$process`, or move it there if it cannot be overridden, and annotate" +
                " it with `@React`."
    }

    @Test
    fun `reject a receptor which a class overloads, rather than overrides`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(NarrowReactingProcess::class.java)
        }

        val process = NarrowReactingProcess::class.java.name
        val superclass = BroadReactingBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(EventMessage)` is annotated with" +
                " `@React`, but it is declared in a supertype of `$process`, and only" +
                " the receptors declared in the class itself are called. Override the function" +
                " in `$process`, or move it there if it cannot be overridden, and annotate" +
                " it with `@React`."
    }

    @Test
    fun `reject a receptor inherited from an interface`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(MixinInheritingProcess::class.java)
        }

        val process = MixinInheritingProcess::class.java.name
        val mixin = ReactingMixin::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$mixin.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is declared in the interface `$mixin`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the function, mark it with `@ContractFor(handler = React::class)` instead of" +
                " `@React` and annotate the overrides with `@React`."
    }

    @Test
    fun `reject a receptor of an interface, even if the class overrides it`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(GenericMixinProcess::class.java)
        }

        val process = GenericMixinProcess::class.java.name
        val mixin = Reacting::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$mixin.on(EventMessage)` is annotated with" +
                " `@React`, but it is declared in the interface `$mixin`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the function, mark it with `@ContractFor(handler = React::class)` instead of" +
                " `@React` and annotate the overrides with `@React`."
    }

    @Test
    fun `reject receptors of a Java interface, whether the class overrides them or not`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(JavaMixinProcess::class.java)
        }

        val process = JavaMixinProcess::class.java.name
        val mixin = ReactingJavaMixin::class.java.name
        val advice = "and only the receptors declared in a concrete handler class are called." +
                " Please move the receptor to the concrete class, or, if the subclasses" +
                " override the method, mark it with `@ContractFor(handler = React.class)`" +
                " instead of `@React` and annotate the overrides with `@React`."
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - The method `$mixin.on(PmProjectCreated)` is annotated with `@React`," +
                " but it is declared in the interface `$mixin`, $advice" +
                "\n - The method `$mixin.on(PmProjectStarted)` is annotated with `@React`," +
                " but it is declared in the interface `$mixin`, $advice"
    }

    @Test
    fun `reject a receptor of an interface which the class does not support`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SubscribingMixinProcess::class.java)
        }

        val process = SubscribingMixinProcess::class.java.name
        val mixin = SubscribingMixin::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$mixin.on(PmTaskAdded)` is annotated with `@Subscribe`," +
                " but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `reject a static receptor of a companion object in the enclosing class`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(StaticReactingProcess::class.java)
        }

        val process = StaticReactingProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$process.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is static, and only instance functions can be receptors." +
                " Please declare it in the class without `@JvmStatic`."
    }

    @Test
    fun `reject a static receptor of an object`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asReactorClass(StaticReactor::class.java)
        }

        val reactor = StaticReactor::class.java.name
        error.message shouldBe "The event reactor class `$reactor` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$reactor.on(PmProjectCreated)` is annotated with" +
                " `@React`, but it is static, and only instance functions can be receptors." +
                " Please declare it in the class without `@JvmStatic`."
    }

    @Test
    fun `reject a static receptor of a Java class`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(StaticReactingJavaProcess::class.java)
        }

        val process = StaticReactingJavaProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a method" +
                " that cannot be a receptor:" +
                "\n - The method `$process.on(PmProjectStarted)` is annotated with" +
                " `@React`, but it is static, and only instance methods can be receptors." +
                " Please remove the `static` modifier."
    }

    @Test
    fun `reject a property getter marked as a receptor`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(ReactingGetterProcess::class.java)
        }

        val process = ReactingGetterProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The getter of the property `$process.reaction` is annotated with" +
                " `@React`, but property accessors cannot be receptors. Please annotate" +
                " a function with `@React` instead."
    }

    @Test
    fun `reject a property setter marked as a receptor, even if its signature matches`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProjectionClass(SubscribingSetterProjection::class.java)
        }

        val projection = SubscribingSetterProjection::class.java.name
        error.message shouldBe "The projection class `$projection` has a function" +
                " that cannot be a receptor:" +
                "\n - The setter of the property `$projection.lastEvent` is annotated with" +
                " `@Subscribe`, but property accessors cannot be receptors. Please annotate" +
                " a function with `@Subscribe` instead."
    }

    @Test
    fun `report only several annotations for a method which breaks other rules too`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(StaticSubscribingProcess::class.java)
        }

        val process = StaticSubscribingProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$process.on(PmProjectStarted)` is annotated with" +
                " `@React` and `@Subscribe`, but a function can have only one receptor" +
                " annotation. Please keep the annotation that matches what the function" +
                " accepts and returns."
    }

    @Test
    fun `reject several annotations supported by the class, along with other problems`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SeveralReceptorsProcess::class.java)
        }

        val process = SeveralReceptorsProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - The function `$process.on(PmProjectStarted)` is annotated with" +
                " `@Command` and `@React`, but a function can have only one receptor" +
                " annotation. Please keep the annotation that matches what the function" +
                " accepts and returns." +
                "\n - The function `$process.on(PmTaskAdded)` is annotated with `@Subscribe`," +
                " but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `reject several annotations in a superclass, even if an override has only one`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SeveralReceptorsInheritingProcess::class.java)
        }

        val process = SeveralReceptorsInheritingProcess::class.java.name
        val superclass = SeveralReceptorsBaseProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$superclass.on(PmProjectStarted)` is annotated with" +
                " `@Command` and `@React`, but a function can have only one receptor" +
                " annotation. Please keep the annotation that matches what the function" +
                " accepts and returns."
    }

    @Test
    fun `reject a process manager class added to a context`() {
        shouldThrow<MisplacedReceptorAnnotationError> {
            applicationOf(singleTenantContext("SubscribingProcesses") {
                add(SubscribingProcess::class.java)
            })
        }
    }

    @Test
    fun `reject the repository of such process managers when the context is built`() {
        shouldThrow<MisplacedReceptorAnnotationError> {
            applicationOf(singleTenantContext("SubscribingProcessRepository") {
                add(SubscribingProcessRepository())
            })
        }
    }

    @Test
    fun `reject an aggregate class added to a context`() {
        shouldThrow<MisplacedReceptorAnnotationError> {
            applicationOf(singleTenantContext("SubscribingAggregates") {
                add(SubscribingAggregate::class.java)
            })
        }
    }

    @Test
    fun `accept a process manager which reacts to events`() {
        val processClass = asProcessManagerClass(ReactingProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectCreated::class.java)).shouldBeTrue()
        applicationOf(singleTenantContext("ReactingProcesses") {
            add(ReactingProcess::class.java)
        })
    }

    @Test
    fun `accept an aggregate which handles commands`() {
        val aggregateClass = asAggregateClass(AssigningAggregate::class.java)

        aggregateClass.commands() shouldBe setOf(CommandClass.from(AggCreateProject::class.java))
        applicationOf(singleTenantContext("AssigningAggregates") {
            add(AssigningAggregate::class.java)
        })
    }

    @Test
    fun `check a handler class in every model class of it`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asEntityClass(SubscribingProcess::class.java)
        }

        error.message shouldStartWith "The process manager class" +
                " `${SubscribingProcess::class.java.name}` has a function"
    }

    /**
     * Describes a `@React` function declared in the given abstract class.
     */
    private fun inAbstractClass(function: String, superclass: String): String =
        "The function `$function` is annotated with `@React`, but it is declared in" +
                " the abstract class `$superclass`, and only the receptors declared in" +
                " a concrete handler class are called. Please move the receptor to" +
                " the concrete class, or, if the subclasses override the function, mark it" +
                " with `@ContractFor(handler = React::class)` instead of `@React` and" +
                " annotate the overrides with `@React`."

    /**
     * Builds an application of the given context and closes it at once.
     */
    private fun applicationOf(context: BoundedContextBuilder) =
        application {
            serverEnvironment = serverEnvironment {}
            add(context)
        }.close()
}
