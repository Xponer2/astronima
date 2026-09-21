https://www.curseforge.com/minecraft/mc-mods/chemlib
ChemLib - Elements & Compounds Library

This library adds over 950+ items to Minecraft, with the intention of adding all known chemical elements, along with many compounds, metals, liquids, and gases that exists in the real world. The purpose of this library is to provide a shared source of items, blocks, and fluids for chemistry and tech mods. It was originally developed exclusively for the Alchemistry mod but can now be used by any mod!



Chem Lib is a simple mod that adds plenty of chemistry related items including:

All 118 chemical elements found on the periodic table.
Ingots, nuggets, dusts, and plates for all elements that make sense (i.e. all except for gases, mercury, iron, gold, etc).
Dozens of chemical compounds, in solid, liquid, and gas forms.
Gases and liquids in bucket or block form (upside-down bucket is for gases, regular bucket is for liquids).
Redstone powered gas lamps and metal blocks for all elements that make sense.
An interactive periodic table of elements that players can craft.


For Developers
To add this library as a dependency for your mod, check out the GitHub(https://github.com/SmashingMods/ChemLib)

----

https://github.com/SmashingMods/AlchemyLib

AlchemyLib is a library mod for sharing code between ChemLib addon mods such as Alchemistry and Techemistry. Previously named alib.

* 1.14.4+ version has no dependencies



* 1.12.2 version requres Shadowfacts' Forgelin

----
JOML (Java OpenGL Math Library)
----
https://modrinth.com/mod/qulib
QuLib is a library mod providing utilities for developing mods:
Utilities for doung Raycasts
Utility methods for bridging different vector math utilities used in Minecraft's code
Kotlin extensions for Joml and Minecraft math related classes
Random extensions
Nbt serialization for Joml
Utilities regarding aim and spread calculations
Available for both Fabric and Forge requiring Fabric Language Kotlin and Kotlin For Forge respectively

In 1.18,2 this mod also packages two java libraries:
Joml - vector math library
Javaluator - expression evaluation library
https://github.com/LubieKakao1212/qulib
----
Apache Commons Math
The Apache Commons Math project is a library of lightweight, self-contained mathematics and statistics components addressing the most common practical problems not immediately available in the Java programming language or commons-lang.
https://mvnrepository.com/artifact/org.apache.commons/commons-math3
----
https://github.com/wisp-forest/lavender
Lavender is tool allowing modders, modpack makers and everybody else to create player guides and other in-game documentation in the form of easy-to-read, intuitive guide books.

Everything is written using easy to learn, familiar and, most importantly, readable markdown with a bunch of special syntax to seamlessly integrate with the game. This is augmented with support for powerful macros and the entirety of the owo-ui framework at your fingertips

Further, for the first time in any guidebook mod (we believe), all books can be viewed in-game when placed in the offhand - extremely useful for referencing an entry while carrying out its instructions

Features
Fully data-driven book authoring with near-instant hot reloading
Optional grouping of entries into categories for easy discovery
Deep linking between entries and categories
Structure/Multiblock visualization and building assistance
Gradual content unlocking, backed by the game's advancement system
Built-in support for visualizing all vanilla recipe types and an easy framework for implementing custom ones
Localization support
Individual bookmarks for each save
Support for extending another mod's books, extremely useful for seamlessly integrating your addon's documentation
----
https://github.com/wisp-forest/owo-lib
A general utility, GUI and config library for modding on Fabric. oωo is generally aimed at reducing code verbosity and making development more ergonomic. It covers a wide range of features from networking and serialization over GUI applications and configuration to data handling and registration.
This is by no means an exhaustive list, for a more complete overview head to https://docs.wispforest.io/owo/features

owo-ui, a fully-featured declarative UI library for building dynamic, beautiful screens with blazingly fast development times
owo-config, a built-in, customizable configuration system built on top of owo-ui. It provides many of the same features as Cloth Config while many new conveniences, like server-client config synchronization, added on top
A fully automatic registration system that is designed to be as generic as possible. It is simple and non-verbose to use for basic registries, yet the underlying API tree is flexible and can also be used for many custom registration solutions
Item Group extensions which allow for sub-tabs inside your mod's group as well as a host of other features like custom buttons, textures and item variant handling
A fully-featured networking layer with fully automatic serialization, handshaking to ensure client compatibility and a built-in solution for triggering parametrized particle events in a side-agnostic manner
Client-sided particle helpers that allow for easily composing multi-particle effects
Rich text translations, allowing you to use Minecraft's text component format in your language files to provide styled text without any code
----
https://github.com/Engine-Room/Flywheel
About
The goal of this project is to provide tools for mod developers so they no longer have to worry about performance, or limitations of Minecraft's archaic rendering engine. That said, this is primarily an outlet for me to have fun with graphics programming.

Instancing
Flywheel provides an alternate, unified path for entity and block entity rendering that takes advantage of GPU instancing. Flywheel gives the developer the flexibility to define their instance formats and write custom shaders to ingest that data.

To accommodate the developer and leave more in the hands of the engine, Flywheel provides a custom shader loading and templating system to hide the details of the CPU/GPU interface.

Getting Started (For Developers)
Add the following repo and dependency to your build.gradle:

repositories {
maven {
name "createmod maven"
url "https://maven.createmod.net/"
}
}

dependencies {
// On forge
compileOnly fg.deobf("dev.engine-room.flywheel:flywheel-forge-api-${minecraft_version}:${flywheel_version}")
runtimeOnly fg.deobf("dev.engine-room.flywheel:flywheel-forge-${minecraft_version}:${flywheel_version}")

    // With loom
    modApi "dev.engine-room.flywheel:flywheel-fabric-api-${minecraft_version}:${flywheel_version}"
    modImplementation "dev.engine-room.flywheel:flywheel-fabric-${minecraft_version}:${flywheel_version}"
}
${flywheel_version} gets replaced by the version of Flywheel you want to use, eg. 1.0.0

${minecraft_version} gets replaced by the version of Minecraft you're on, eg. 1.20.1

For a list of available Flywheel versions, you can check the maven.

If you aren't using mixed mappings (or just want to be safe), add the following properties to your run configurations:

property 'mixin.env.remapRefMap', 'true'
property 'mixin.env.refMapRemappingFile', "${projectDir}/build/createSrgToMcp/output.srg"
This ensures that Flywheel's mixins get properly loaded in your dev env.
----
https://github.com/bernie-g/geckolib
GeckoLib is an animation and rendering engine for Minecraft Mods, with support for complex 3D keyframe-based animations, 30+ easings, concurrent animation support, sound and particle keyframes, event keyframes, and more. Available for Forge, Fabric, and NeoForge
https://wiki.geckolib.com/
----
https://github.com/FlashyReese/nuit
Nuit
A custom skybox engine for Minecraft resource packs and mods.

Nuit is the successor to FabricSkyBoxes. It provides a JSON-driven skybox format with keyframe fades, rotation, conditions, fog control, decorations, animated textures, and support for both Fabric and NeoForge.

Wiki and format documentation | Legacy documentation | GitHub

Logo by UsernameGeri.

Status
Nuit is currently in beta. The format and API are stable enough for resource-pack development, but some behavior may still evolve before a final 1.0.0 release.

Current development target: Minecraft 1.21.11.

Supported loaders:

Fabric
NeoForge

Features
JSON-based custom skybox format
Keyframeable fade and rotation
Biome, dimension, weather, height, position, and world conditions
Custom fog color and density behavior
Vanilla overworld/end skybox integration
Square textured, multi-textured, monocolor, and decoration skyboxes
Animated texture support with optional frame interpolation
Runtime API for mods to register and manage skyboxes
Multiloader architecture for Fabric and NeoForge
----
EJML
A fast and easy to use dense and sparse matrix linear algebra library written in Java.
https://mvnrepository.com/artifact/org.ejml/ejml-core
----
https://github.com/cdk/cdk
The Chemistry Development Kit (CDK)
Copyright © 1997-2026 The CDK Development Team

License: LGPL v2, see LICENSE.txt

Home Page | JavaDoc | Wiki | Issues | Mailing List

Introduction
The CDK is an open-source Java library for cheminformatics and bioinformatics.

Key Features:

Molecule and reaction valence bond representation.
Read and write file formats: SMILES, SDF, InChI, Mol2, CML, and others.
Efficient molecule processing algorithms: Ring Finding, Kekulisation, Aromaticity.
Coordinate generation and rendering.
Canonical identifiers for fast exact searching.
Substructure and SMARTS pattern searching.
ECFP, Daylight, MACCS, and other fingerprint methods for similarity searching.
QSAR descriptor calculations
Install
The CDK is a class library intended to be used by other programs, it will not run as a stand-alone program.

The library is built with Apache Maven and currently requires Java 1.7 or later. From the root of the project run to build the JAR files for each module. The bundle/target/ directory contains the main JAR with all dependencies included:

$ mvn install
You can also download a pre-built library JAR from releases.

Include the main JAR on the Java classpath when compiling and running your code:

$ javac -cp cdk-2.12.jar MyClass.java
$ java -cp cdk-2.12.jar:. MyClass
If you are using Maven, you can use the uber cdk-bundle to grab everything, note it is much more efficient to use include the modules you need:

<dependency>
  <artifactId>cdk-bundle</artifactId>
  <groupId>org.openscience.cdk</groupId>
  <version>2.12</version>
</dependency>
If you are a Python user, the Cinfony project provides access via Jython. Noel O'Boyle's Cinfony provides a wrapper around the CDK and over toolkits exposing core functionality as a consistent API. ScyJava can also be used, as explain in ChemPyFormatics.

Further details on building the project in integrated development environments (IDEs) are available on the wiki:

Building the CDK
Maven Reporting Plugins
Getting Help
The Toolkit-Rosetta Wiki Page provides some examples for common tasks. If you need help using the CDK and have questions please use the user mailing list, cdk-user@lists.sf.net (you must subscribe here first to post).
Maven Dependency: org.openscience.cdk:cdk-bundle:2.12 (or modularize with specific tags like cdk-smiles)
----
OpenChemLib
Open Source Chemistry Library
https://mvnrepository.com/artifact/com.actelion.research/openchemlib
----
Lodestone is a library used by all mods under the Lodestar team, containing important backend code mostly used for rendering.

Used by:
Fundamental Forces
Malum
Embers 2
https://github.com/LodestarMC/Lodestone
Lodestone is a library used by all mods under the Lodestar team, containing important backend code mostly used for rendering.

Features:
A lot of shaders
Various helper classes & utilities
A simple screenshake implementation
Some commonly used attributes in our mods
A system allowing for custom fire effects applied to entities
A particle system with a huge amount of per-particle configuration
A simple system for multiblock structures & block entity inventory handlers
A system for onscreen GUI-side particles with similar configuration to our other particle system
A world event system, similar to entities but saved, rendered, and ticked per dimension, rather than per chunk
A texture loader implementation; allowing for duplicating vanilla assets at a new directory during runtime. Also allows modifying the copied texture in various ways

…And more things we can't be bothered to write down!
Lodestone: This hits three of your requests (rays/beams, magic mods, and better graphics). It is the backbone library used by the Lodestar team (creators of the magic mod Malum and the tech/magic mod Embers). It provides a highly optimized, data-driven framework for rendering glowing VFX, bezier curve particle paths, laser beams (rays), and screen-space bloom effects.
Iris / Sodium / Oculus (API Hooks): If you want your mod's graphics to look good, you must ensure your custom renderers don't break when users install shader packs. Always test against the Iris API (Fabric) or Oculus (Forge) to ensure your custom shaders and buffers respect the deferred rendering pipeline.
----
JGraphT: This is a standard Java math library for graph theory. You treat your generators and machines as "Nodes" (vertices) and your wires as "Edges". Whenever a player places or breaks a wire, you update the JGraphT graph. Every tick, you just ask the graph "What is the maximum flow of energy from Generator A to Machine B?" using built-in algorithms (like push-relabel or maximum flow) completely independently of the physical blocks.
https://github.com/jgrapht/jgrapht
GraphT


Released: April 10, 2026

Written by Barak Naveh and Contributors

(C) Copyright 2003-2026, by Barak Naveh and Contributors. All rights reserved.

Please address all contributions, suggestions, and inquiries to the user mailing list

Introduction
JGraphT is a free Java class library that provides mathematical graph-theory objects and algorithms. It runs on Java 2 Platform (requires JDK 21 or later starting with JGraphT 1.6.0).

JGraphT may be used under the terms of either the

GNU Lesser General Public License (LGPL) 2.1 https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html
or the

Eclipse Public License (EPL) https://www.eclipse.org/legal/epl-2.0/
As a recipient of JGraphT, you may choose which license to receive the code under.

For detailed information on the dual license approach, see https://github.com/jgrapht/jgrapht/wiki/Users:-Relicensing.

A copy of the EPL license and the LPGL license is included in the download.

Please note that JGraphT is distributed WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.

Please refer to the license for details.

SPDX-License-Identifier: LGPL-2.1-or-later OR EPL-2.0
Release Contents
The files below make up the table of contents for a release distribution archive (produced by mvn package):

README.md this file

CONTRIBUTORS.md list of contributors

HISTORY.md changelog

license-EPL.txt Eclipse Public License 2.0

license-LGPL.txt GNU Lesser General Public License 2.1

javadoc/ Javadoc documentation

lib/ JGraphT libraries and dependencies:

jgrapht-core-x.y.z.jar core library
jgrapht-demo-x.y.z.jar demo classes
jgrapht-opt-x.y.z.jar optimized graph implementations
jgrapht-ext-x.y.z.jar extensions
jgrapht-io-x.y.z.jar Importers/Exporters for various graph formats
jgrapht-osm-x.y.z.jar OpenStreetMap road-graph integration (GPKG preprocessor + CSV loader + Haversine A* heuristic)
jgrapht-guava-x.y.z.jar Adapter classes for the Guava library
jgrapht-unimi-dsi-x.y.z.jar Webgraph adapter and succinct graph implementations
jgraphx-a.b.c.jar JGraphX dependency library
jheaps-x.y.jar JHeaps library
antlr4-runtime-x.y.jar ANTLR parser runtime
commons-lang3-x.y.z.jar Apache Commons Lang library
commons-text-x.y.jar Apache Commons Text library
fastutil-x.y.z.jar Fastutil library
guava-x.y-jre.jar Guava library
failureaccess-x.y-jre.jar companion for Guava library
jsap-x.y.jar Jsap library
logback-classic-x.y.z.jar Logger
logback-core-x.y.z.jar Logger
slf4j-api-x.y.z.jar Logger api
sqlite-jdbc-x.y.z.jar SQLite JDBC driver (used by jgrapht-osm to read GeoPackage files)
sux4j-x.y.z.jar Sux4j library
webgraph-x.y.z.jar Webgraph library
webgraph-big-z.y.z.jar Webgraph big library
apfloat-x.x.x.jar Apfloat library
source/ complete source tree used to build this release

Getting Started
The JGraphT wiki provides various helpful pages for new users, including a How to use JGraphT in your projects page. The package org.jgrapht.demo includes small demo applications to help you get started. If you spawn your own demo app and think others can use it, please send it to us and we will add it to that package.

To run the graph visualization demo from the downloaded release, try executing this command in the lib directory:

java -jar jgrapht-demo-x.y.z.jar
More information can be found on the user pages of our wiki. Finally, all classes come with corresponding test classes. These test classes contain many examples.

To help us understand how you use JGraphT, and which features are important to you, tell us how you are using JGraphT, and cite the usage of JGraphT in your book, paper, website, or technical report.

Using via Maven
Starting from 0.9.0, every JGraphT release is published to the Maven Central Repository. You can add a dependency from your project as follows:

<groupId>org.jgrapht</groupId>
<artifactId>jgrapht-core</artifactId>
<version>1.5.3</version>
Starting with version 1.5.3, you can verify that the signing key GPG fingerprint matches:

John Sichi	<jsichi@gmail.com>	78F3 89DC 7C11 455E AD88  97EE 24AE 93BA FAF1 CAD9
We have also started auto-publishing SNAPSHOT builds for every successful commit to master. To use the bleeding edge:

<groupId>org.jgrapht</groupId>
<artifactId>jgrapht-core</artifactId>
<version>1.6.0-SNAPSHOT</version>
and make sure the snapshot repository is enabled:

<repositories>
  <repository>
    <name>Central Portal Snapshots</name>
    <id>central-portal-snapshots</id>
    <url>https://central.sonatype.com/repository/maven-snapshots</url>
    <releases>
      <enabled>false</enabled>
    </releases>
    <snapshots>
      <enabled>true</enabled>
    </snapshots>
  </repository>
</repositories>
Upgrading Versions
To help upgrading, JGraphT maintains a one-version-backwards compatibility. While this compatibility is not a hard promise, it is generally respected. (This policy was not followed for the jump from 0.6.0 to 0.7.0 due to the pervasive changes required for generics.) You can upgrade via:

The safe way: compile your app with the JGraphT version that immediately follows your existing version and follow the deprecation notes, if they exist, and modify your application accordingly. Then move to the next version, and on, until you're current.
The fast way: go to the latest JGraphT right away - if it works, you're done.
Reading the change history is always recommended.

Documentation
A local copy of the Javadoc HTML files is included in the distribution. The latest version of these files is also available online.

Dependencies
JGraphT requires JDK 21 or later to build starting with version 1.6.0.
JHeaps is a library with priority queues. JHeaps is licensed under the terms of the Apache License, Version 2.0.
JUnit is a unit testing framework. You need JUnit only if you want to run the unit tests. JUnit is licensed under the terms of the Eclipse Public License - v 2.0. The JUnit tests included with JGraphT have been created using JUnit 6.
XMLUnit extends JUnit with XML capabilities. You need XMLUnit only if you want to run the unit tests. XMLUnit is licensed under the terms of the BSD License.
JGraphX is a graph visualizations and editing component (the successor to the older JGraph library). You need JGraphX only if you want to use the JGraphXAdapter to visualize the JGraphT graph interactively via JGraphX. JGraphX is licensed under the terms of the BSD license.
ANTLR is a parser generator. It is used for reading text files containing graph representations, and is only required by the jgrapht-io module. ANTLR v4 is licensed under the terms of the BSD license.
Guava is Google's core libraries for Java. You need Guava only if you are already using Guava's graph data-structures and wish to use our adapter classes in order to execute JGraphT's algorithms. Only required by the jgrapht-guava module.
Apache Commons Proper is an Apache project containing reusable Java components. The packages commons-text and commons-lang3. which provide additional utilities for String manipulation are only required by the jgrapht-io module. The package commons-math is only required by the jgrapht-unimi-dsi module.
fastutil provides a collection of type-specific maps, sets, lists and queues with a small memory footprint and fast access and insertion. Fastutil is only required by the jgrapht-opt module.
webgraph provides a framework for graph compression enabling management of very large graphs. Webgraph is only required by the jgrapht-unimi-dsi module.
sux4j provides implementations of basic succinct data structures. Sux4j is only required by the jgrapht-unimi-dsi module.
jsap provides a simple argument parser. Jsap is only required by the jgrapht-unimi-dsi module.
sqlite-jdbc is a JDBC driver for SQLite used to read OGC GeoPackage (.gpkg) files. It is only required by the jgrapht-osm module. sqlite-jdbc is licensed under the terms of the Apache License, Version 2.0.
apfloat provides support for high performance arbitrary precision arithmetic. Apfloat is licensed under the terms of the MIT license.
Online Resources
The JGraphT website is at https://www.jgrapht.org. You can use this site to:

Obtain the latest version: latest version and all previous versions of JGraphT are available online.
Report bugs: if you have any comments, suggestions or bugs you want to report.
Get support: if you have questions or need help with JGraphT.
There is also a wiki set up for everyone in the JGraphT community to share information about the project. For support, refer to our support page

Source code is hosted on github. You can send contributions as pull requests there.

Your Improvements
If you add improvements to JGraphT please send them to us as pull requests on github. We will add them to the next release so that everyone can enjoy them. You might also benefit from it: others may fix bugs in your source files or may continue to enhance them.

Thanks
With regards from

Barak Naveh, JGraphT Project Creator

John Sichi, JGraphT Project Administrator

Joris Kinable, JGraphtT Project Reviewer/Committer and Release Manager

Dimitrios Michail, JGraphT Project Reviewer/Committer
Maven: org.jgrapht:jgrapht-core:1.5.2 (Available on Maven Central)

Forge Energy (FE) / TeamReborn Energy API (Fabric): Always interface your internal math with the standard modding API energy capabilities so your machines can interact with other mods.
----
To fill a room with gas, you need to calculate the volume of the room. This requires running a 3D "Flood Fill" or Breadth-First Search (BFS) algorithm to detect where the walls are. Doing this in standard Java will cause massive lag due to garbage collection.Fastutil: Standard Java collections (like HashSet<BlockPos>) use "boxing", which wastes a lot of memory and CPU cycles when dealing with thousands of blocks. Fastutil provides primitive, unboxed collections. When your gas expands, you convert the Minecraft BlockPos into a primitive long (BlockPos.asLong()), and store it in a Fastutil LongOpenHashSet. This allows you to process thousands of block checks for gas physics per tick with virtually zero performance impact.  GitHub: vigna/fastutilMaven: it.unimi.dsi:fastutil:8.5.12
Welcome to fastutil!
Maven Central javadoc

Introduction
fastutil extends the Java™ Collections Framework by providing type-specific maps, sets, lists and queues with a small memory footprint and fast access and insertion; it also provides big (64-bit) arrays, sets and lists, and fast, practical I/O classes for binary and text files. It is free software distributed under the Apache License 2.0.

The classes implement their standard counterpart interface (e.g., Map for maps) and can be plugged into existing code. Moreover, they provide additional features (such as bidirectional iterators) that are not available in the standard classes.

Besides objects and primitive types, fastutil classes provide support for references, that is, objects that are compared using the equality operator rather than the equals() method.

The sources are generated using a C preprocessor, starting from a set of driver files. You can peek at the javadoc-generated documentation. In particular, the overview explains the design choices used in fastutil.

Core jar
If the standard fastutil jar is too large, there is a core jar containing only data structures specific for integers, longs and doubles. Note that those classes are duplicated in the standard jar, so if you are depending on both (for example, because of transitive dependencies) you should exclude the core jar.

You can also create a small, customized fastutil jar (which you can put in your repo, local maven repo, etc.) using the find-deps.sh shell script. It has mild prerequisites, as only the jdeps tool is required (bundled with JDK 8). It can be used to identify all fastutil classes your project uses and build a minimized jar only containing the necessary classes.

Building
First, you have to make sources to get the actual Java sources. After that, ant jar will generate a single jar file; ant javadoc will generate the API documentation; ant junit will run the unit tests.

If you want to obtain the two jars above, you have to run the script split.sh, and then ant osgi-rest.

The Java sources are generated using a C preprocessor. The gencsource.sh script reads in a driver file, that is, a Java source that uses some preprocessor-defined symbols and some conditional compilation, and produces a (fake) C source, which includes the driver code and some definitions that customize the environment.

Speed
fastutil provides in many cases the fastest implementations available. You can find many other implementations of primitive collections (e.g., HPPC, Koloboke, etc.). Sometimes authors are a little bit quick in defining their implementations the “fastest available“: the truth is, you have to take decisions in any implementation. These decisions make your implementation faster or slower in different scenarios. I suggest to always test speed within your own application, rather than relying on general benchmarks, and ask the authors for suggestions about how to use the libraries in an optimal way. In particular, when testing hash-based data structures you should always set explicitly the load factor, as speed is strongly dependent on the length of collision chains.

Big Data Structures
With fastutil 6, a new set of classes makes it possible to handle very large collections: in particular, collections whose size exceeds 231. Big arrays are arrays-of-arrays handled by a wealth of static methods that act on them as if they were monodimensional arrays with 64-bit indices, and big lists provide 64-bit list access. The size of a hash big set is limited only by the amount of core memory.

Discussion
There is a discussion group about fastutil. You can join or send a message.
https://github.com/vigna/fastutil
----
If your science mod involves real-world physics, you will quickly go insane trying to track variables (e.g., "Was this float for Temperature in Celsius or Kelvin? Was this fluid volume in millibuckets or liters?").Indriya (JSR 385 Reference Implementation): This is the official Java standard library for Units of Measurement. It allows you to strictly type your numbers to a scientific unit. You can write code that literally multiplies 10 * Amperes by 5 * Ohms, and Indriya will safely return 50 * Volts. This prevents mathematical bugs when converting energy types, gas pressures, or temperatures.  GitHub: unitsofmeasurement/indriyaMaven: tech.units:indriya:2.1.3 (Available on Maven Central)  
https://github.com/unitsofmeasurement/indriya
Indriya
JSR 385 - Reference Implementation

Maven Central Version javadoc CircleCI Codacy Badge Coverage Status stability-stable License Join the chat at https://gitter.im/unitsofmeasurement/indriya

This implementation aims at Java 8 and above.

To use JPMS Java 11 or above is required.

Planning
Average time to resolve an issue Percentage of issues still open
----
Digital Logic & Circuit Simulation (LogicNG)If your science mod involves complex redstone replacements, microcontrollers, or digital logic gates (like building multiplexers or ALUs in-game), you need a proper boolean solver.What it does: LogicNG is a 100% Java library for creating, manipulating, and solving Boolean formulas. Instead of writing messy, nested if/else checks for custom circuit boards, you build a formula and let the solver evaluate the output instantly.  GitHub: logic-ng/LogicNGMaven Central: org.logicng:logicng:2.6.2  
https://github.com/logic-ng/LogicNG
----
Thermodynamics & Gas/Fluid States (CoolProp)If your mod involves realistic gases, cryogenics, or steam turbines, don't invent fake math for fluid expansion.What it does: CoolProp is the open-source industry standard for thermodynamic and transport properties. It provides accurate equations of state (density, pressure, enthalpy) for over 130 real-world fluids and gases (like Nitrogen, Helium, Water/Steam). It is written in C++ but provides a fully-featured Java wrapper.  GitHub: CoolProp/CoolPropWebsite: coolprop.org (Follow their docs for Java JNI integration).
https://github.com/CoolProp/CoolProp
----
Pure Java Collision & Physics (Dyn4j)
Minecraft's default Axis-Aligned Bounding Box (AABB) physics are terrible for anything rotating or moving diagonally.

What it does: Dyn4j is a 100% Java 2D physics engine that is extremely fast and completely garbage-collection friendly. If you are building 2D UI minigames, custom moving contraptions, or evaluating complex bounding-box intersections without relying on Minecraft's tick loop, this is the tool.

GitHub: dyn4j/dyn4j

Maven Central: org.dyn4j:dyn4j:4.3.0
https://github.com/dyn4j/dyn4j
----
dvanced Entity & Animation Framework (Citadel)If your science mod includes robotic entities, drones, or complex moving machinery that acts as an entity rather than a block, GeckoLib isn't your only option.What it does: Citadel is the core animation and data library used by Alex's Mobs and Alex's Caves. It features incredibly smooth code-driven animations, advanced hitboxes, and a highly optimized rendering pipeline that plays very nicely with modern Minecraft lighting engines.  CurseForge: CitadelGitHub: AlexModGuy/Citadel
https://github.com/AlexModGuy/Citadel
----
Chunk Loading & Processing (Loadstone)A massive issue with factory and science mods is that your elaborate chemical plants and gas chambers stop calculating the moment the player walks 128 blocks away.What it does: Rather than writing your own chunk-loading ticketing system (which is notoriously difficult to get right without causing memory leaks or server crashes), hook into Loadstone. It provides a reliable, tiered chunk-loading API that saves state to disk and handles server restarts flawlessly.  CurseForge: Loadstone - Chunk Loader  GitHub: TheDeathlyCow/loadstone
----
Code & Scripting Integration (KubeJS)
If you are building a modpack and want to tie all these science mods together, you need a way to manipulate recipes, tags, and events dynamically without writing a new compiled mod every time.

What it does: KubeJS uses Rhino to run JavaScript bindings directly inside Minecraft. You can use it to create custom machine recipes, intercept block-click events, or even generate custom fluids and items on the fly using JavaScript scripts.

CurseForge: KubeJS

GitHub: KubeJS-Mods/KubeJS
https://github.com/kube-mods/kubejs
----
Concurrency, Memory & Ring Buffers (Java Maven)
When offloading simulations (gas grids, neural computation, or fluid dynamics) from Minecraft's main server thread, standard java.util.concurrent locks cause thread contention. These libraries provide zero-allocation, lock-free primitives:

JCTools (Java Concurrency Tools): Lock-free, non-blocking queues (MPSC, SPSC, MPMC) designed for ultra-low latency. Standard Java ArrayBlockingQueue uses locks; JCTools uses low-level memory intrinsics to pass millions of simulation events between worker threads and the main server tick per second with zero garbage collector pressure.

GitHub: JCTools/JCTools

Maven Central: org.jctools:jctools-core:4.0.5

LMAX Disruptor: A high-performance inter-thread messaging library based on the Ring Buffer pattern. Ideal for event-driven architectures where multiple machines or sensors broadcast telemetry to a central processing pipeline.

GitHub: LMAX-Exchange/disruptor

Maven Central: com.lmax:disruptor:4.0.0

Agrona: Developed by Real Logic, Agrona provides direct, off-heap memory-mapped buffers, primitive collections, and high-performance agent loops (OneToOneConcurrentArrayQueue, UnsafeBuffer). Excellent for handling raw binary buffers and telemetry.

GitHub: real-logic/agrona

Maven Central: org.agrona:agrona:1.22.0
----
Procedural Generation & Noise Mathematics (Java Maven)
If you are creating custom dimensions, chemical ore deposits, planetary atmospheres, or terrain deformation:

FastNoiseLite: An extremely fast, portable noise generation library. It supports SIMD-accelerated Simplex, Perlin, Cellular (Voronoi), Cubic, and Value noise with built-in fractal bounding (Brownian Motion, Ridged, Ping-Pong). It vastly outperforms Minecraft's internal noise classes.

GitHub: Auburn/FastNoiseLite

Maven Central: com.github.auburn:fastnoiselite:1.1.1

Jafama (Java Fast Math): A drop-in, zero-overhead replacement for java.lang.Math and StrictMath. It accelerates trigonometric functions, square roots, logarithms, and powers via lookup tables and Taylor approximations with minimal floating-point precision loss.

GitHub: jeffhain/jafama

Maven Central: net.jafama:jafama:2.3.2
----
Audio Synthesis & Digital Signal Processing (DSP) (Java Maven)
If you need dynamic machine sound design (e.g., changing motor pitch based on electrical load, radio filters, or chemical synthesizer noise):

Beads: A flexible, real-time Java audio processing and algorithmic music synthesis library. It allows you to build modular audio synthesis pipelines, custom oscillators, envelope followers, and dynamic bandpass/reverb filters in pure Java before streaming data to OpenAL.

GitHub: orsjb/beads

Maven Central: net.beadsproject:beads:3.2

JOrbis / JCodec: Lightweight native Java decoders for Ogg Vorbis audio streams and multimedia playback. Useful if you want to stream dynamic in-game radio feeds, computer terminal videos, or custom audio formats without packaging native binary libraries.

GitHub: jcodec/jcodec

Maven Central: org.jcodec:jcodec:0.2.5
----
Bytecode Manipulation & Dynamic Injection (Java / Modding)
For hooking into internal game classes, patching third-party compatibility, or creating dynamic proxies:

Byte Buddy: A code generation and analysis library for creating, modifying, and instrumenting Java classes during runtime, without the complexity of writing raw JVM bytecode directly via ASM.

GitHub: raphw/byte-buddy

Maven Central: net.bytebuddy:byte-buddy:1.14.18

MixinExtras: A vital companion library for SpongePowered Mixin that introduces advanced annotations like @WrapOperation, @ModifyExpressionValue, @Share, and @Local. It prevents conflicting bytecode injection crashes when multiple mods modify the exact same method.

GitHub: LlamaLad7/MixinExtras

Maven: io.github.llamalad7:mixinextras-common:0.4.1
----
Mod Architecture, Automated DataGen & Registries (Minecraft)
Registrate: A fluent, builder-style registration framework. Instead of manually writing JSON models, blockstates, loot tables, tags, localization keys, and registry entries across dozens of directories, Registrate generates them programmatically during DataGen from a single chain of Java calls.

GitHub: tterrag1098/Registrate

CurseForge: Registrate

Architectury API: If you want your science mod or its dependencies to run on both Fabric/Quilt and Forge/NeoForge from a single codebase, Architectury abstracts loader-specific logic (fluid registration, networking, item handlers, event loops) into unified interfaces.

GitHub: architectury/architectury-api

CurseForge: Architectury API

Cloth Config / YetAnotherConfigLib (YACL): Modern, responsive configuration screens. YACL is designed specifically for complex GUIs, supporting live previews, color pickers, nested controller trees, and keybind listeners.

GitHub (YACL): isxander/YetAnotherConfigLib

GitHub (Cloth): shedaniel/cloth-config
---
Embedded Scripting Engines (Java Maven)
If you want in-game programmable computers, automated robots, or user-configurable machine logic:

LuaJ: A lightweight, pure-Java implementation of the Lua 5.2 programming language designed specifically for embedding into Java applications. It creates sandboxable Lua states so players can run automation scripts without security risks to the host machine.

GitHub: luaj/luaj

Maven Central: org.luaj:luaj-jse:3.0.1

MVEL (MVFLEX Expression Language): A powerful, bytecode-compiled Java expression evaluator. Ideal for defining dynamic machine math formulas (e.g., custom energy-efficiency scaling equations) inside JSON or config files that compile down to native Java execution speed.

GitHub: mvel/mvel

Maven Central: org.mvel:mvel2:2.5.2.Final
----
Diagnostics & Performance Profiling (Minecraft)
Spark: The industry-standard CPU, RAM, and tick profiler for Minecraft. It includes memory allocation trackers, bytecode engine samplers, async thread visualizers, and GC activity inspection to identify micro-stutters in custom rendering and background tick logic.

GitHub: lucko/spark

CurseForge: spark
----
Let’s dive deeper into data architecture and low-level systems. If your mod scales up to handle complex industrial logistics, smart machinery, and high-frequency automation loops, you need tools for off-heap memory management, efficient serialization, and advanced spatial routing.

1. Data Storage & Logistics (Off-heap & Serialization)
   When machinery starts tracking millions of items or processing complex fluid networks, standard Minecraft NBT serialization will bottleneck the server thread due to Java Garbage Collection (GC) pauses.

Chronicle Map: An incredibly fast, off-heap key-value store utilizing memory-mapped files. It completely bypasses the JVM heap, capable of millions of read/write operations per second with microsecond latency. If you are building extensive automated logistics layouts or caching multi-block machine states, this prevents memory bloat.

GitHub: OpenHFT/Chronicle-Map

Maven Central: net.openhft:chronicle-map:3.24.4

MessagePack (msgpack-java): For syncing dense scientific data arrays, telemetry, or custom UI states between the server and the client, JSON is too slow and verbose. MessagePack is a highly optimized binary serialization format that packs data tightly, significantly reducing network payload sizes.

GitHub: msgpack/msgpack-java

Maven Central: org.msgpack:msgpack-core:0.9.3

2. AI, Robotics & Automation
   If your mod includes drones, automated collection golems, or smart base-defense systems, Minecraft’s default Goal AI system is far too rigid and limited.

gdx-ai (from libGDX): A standalone Java artificial intelligence framework. It provides robust implementations of Behavior Trees, State Machines, A* pathfinding, and Steering Behaviors for smooth entity movement. It allows you to write complex drone logic completely independently of the standard Minecraft tick cycle.

GitHub: libgdx/gdx-ai

Maven Central: com.badlogicgames.gdx:gdx-ai:1.8.2

3. Hardware Metrics & OS Integration
   For hardcore sci-fi mods where in-game terminal screens or diagnostic tools need to reflect actual server environments.

OSHI (Operating System and Hardware Information): A JNA-backed library that allows you to read physical hardware metrics directly from Java without writing custom C++ JNI wrappers. You can hook this into your custom UI rendering to display the host machine's actual CPU thread load, memory usage, or thermal states on an in-game monitor.

GitHub: oshi/oshi

Maven Central: com.github.oshi:oshi-core:6.4.2

4. Deep Minecraft API Integration
   To ensure your mod doesn't exist in a vacuum, its scientific instruments, custom fluids, and power grids must interface cleanly with the broader modding ecosystem.

Applied Energistics 2 (AE2) API: If your mod introduces advanced chemical processing or data-driven item routing, integrating with AE2 is practically mandatory. Hooking into the API allows your custom machines to function as native nodes on an ME network, handle P2P tunneling logic, and push/pull automated crafting requests.

GitHub: AppliedEnergistics/Applied-Energistics-2

Maven (Fabric example): appeng:appliedenergistics2-fabric:15.0.7-beta

Valkyrien Skies (API): Standard Minecraft physics rely heavily on strict Axis-Aligned Bounding Box (AABB) collision models, which break down entirely if you attempt diagonal or rotational movement. Valkyrien Skies intercepts the physics engine, allowing block grids to maintain precise collision meshes while rotating through arbitrary matrices. If you are building centrifuges, custom physics entities, or spatial ships, this framework handles the heavy mathematical lifting.

GitHub: ValkyrienSkies/Valkyrien-Skies-2

5. Spatial Geometry & Complex Volumes
   When dealing with scanning radars, radiation zones, or volumetric gas expansions, calculating block intersections using standard nested for loops is highly inefficient.

JTS Topology Suite: The gold standard for 2D and 3D spatial geometry in Java. It allows you to define complex polygonal boundaries (like a rapidly expanding gas cloud or an irregular forcefield), compute intersections, unions, and run highly optimized queries to check if a specific coordinate vector falls within a calculated zone.

GitHub: locationtech/jts

Maven Central: org.locationtech.jts:jts-core:1.19.0
----
Custom Programming Languages & Parsers (Microcontrollers)
If you want to create your own in-game assembly language or a high-level scripting language for programmable routers and robot turtles (similar to OpenComputers or ComputerCraft), you need a parser generator.

ANTLR (ANother Tool for Language Recognition): The most powerful parser generator for Java. You write a grammar file (.g4) defining your language's syntax (loops, variables, boolean logic), and ANTLR generates the Java classes required to lex, parse, and walk the Abstract Syntax Tree (AST). It is incredibly fast and prevents you from writing fragile, regex-based string evaluators.

GitHub: antlr/antlr4

Maven Central: org.antlr:antlr4-runtime:4.13.1

2. High-Performance Caching (Simulation Throttling)
   When you have hundreds of machines doing complex matrix calculations (like Dijkstra's algorithm for power grids) or fluid thermodynamics, you cannot run those math functions every tick. You need to cache the results and only invalidate them when the physical environment changes.

Caffeine: A near-optimal caching library for Java that vastly outperforms standard ConcurrentHashMap or Guava caches. It uses the Window TinyLfu eviction policy, providing incredibly high hit rates. You can configure it to hold the results of expensive block-scanning or pathfinding operations and automatically expire them based on time or memory pressure.

GitHub: ben-manes/caffeine

Maven Central: com.github.ben-manes.caffeine:caffeine:3.1.8

3. Native Code Integration (Rust / C++ via FFI)
   If you have existing voxel physics, fluid dynamics, or custom AABB collision algorithms written in C++ or Rust and want to use them in your Java mod without the miserable boilerplate of standard JNI.

JNR-FFI (Java Native Runtime): Allows you to load .dll or .so files natively and call C/Rust functions directly from Java using simple interfaces. It abstracts away the JNI layer, meaning you can compile a highly optimized fluid simulation engine in Rust, expose a C-ABI, and pass Java arrays (or direct ByteBuffers) straight into the native memory space for processing.

GitHub: jnr/jnr-ffi

Maven Central: com.github.jnr:jnr-ffi:2.2.15

4. Advanced Serialization (Byte Streams & Deep Cloning)
   When you need to save massive, nested NBT structures (like a fully recorded history of a nuclear reactor's state, or an entire chunk's custom gas data), standard Java serialization and Minecraft NBT are bottlenecks.

Kryo: A fast and efficient object graph serialization framework for Java. Kryo dynamically generates bytecode to serialize Java objects directly to byte arrays without needing annotations or interfaces. It is heavily used in networking and game development to blast massive amounts of state data across a server-client connection with zero overhead.

GitHub: EsotericSoftware/kryo

Maven Central: com.esotericsoftware:kryo:5.5.0

5. In-Game Documentation & Multiblocks
   A science mod is useless if players can't figure out how to build the particle accelerator. While owo-lib / Lavender handles modern UI, there is an established standard for guidebooks.

Patchouli: The absolute standard for data-driven, in-game guidebooks. It requires zero Java code to add pages; everything is handled via JSON. Its strongest feature is the Multiblock Visualizer, which renders a transparent, layered 3D hologram in the world, showing the player exactly which blocks to place where to construct complex machinery.

GitHub: VazkiiMods/Patchouli

CurseForge: Patchouli
----
1. Factory Optimization & Linear Programming
   If your mod involves complex chemical processing chains (like GregTech or Factorio), players will need to calculate optimal ratios. If you want to build an in-game "Factory Planner" terminal or an auto-crafter that mathematically balances fluid/item inputs, you need an operations research solver.

Apache Commons Math: A massive library of lightweight, self-contained mathematics and statistics components. Its most important feature for a tech mod is the Simplex Solver for Linear Programming. You can feed it a set of constraints (e.g., "Machine A produces 50mb of gas, Machine B consumes 15mb, optimize for maximum output without stalling"), and it will instantly calculate the perfect ratio of machines required.

GitHub: apache/commons-math

Maven Central: org.apache.commons:commons-math3:3.6.1

2. Embedded Databases & Data Persistence
   For storing server-wide faction permissions, complex economic ledgers, or massive logs of a nuclear reactor's telemetry over time, Minecraft's NBT format is terribly inefficient.

H2 Database Engine: A wildly fast, open-source SQL database written in pure Java. It runs entirely embedded within the same JVM as the Minecraft server. It requires no external installation or background services. You can use standard relational database queries (SQL) to search, filter, and manage millions of rows of custom mod data, and it saves everything into a single .mv.db file in the server's world folder.

GitHub: h2database/h2database

Maven Central: com.h2database:h2:2.2.224

3. Cryptography & In-Game Cybersecurity
   If your science mod features encrypted radio channels, hackable terminal networks, or secure door locks that players can attempt to bypass using signal jammers, you need real cryptography.

Bouncy Castle: The definitive Java library for cryptographic APIs. Instead of writing fake "hacker" minigames, you can use Bouncy Castle to generate actual RSA key pairs for in-game computer terminals. A player's "Security Card" item could hold a real encrypted payload, making your mod's security systems genuinely mathematically sound and un-spoofable by packet-editing cheats.

GitHub: bcgit/bc-java

Maven Central: org.bouncycastle:bcprov-jdk18on:1.78.1

4. Server Telemetry & Observability
   If you are designing a highly technical modpack, server administrators (and advanced players) will want to monitor their infrastructure precisely.

Micrometer / Prometheus Java Client: Micrometer is the standard metrics facade for Java. By instrumenting your mod's machines (e.g., tracking "Energy Generated per Tick", "Fluid Routed per Second", or "Processing Latency"), you can expose this data to an external Prometheus endpoint. This allows server owners to build beautiful real-time Grafana dashboards showing the exact performance and output of the players' in-game factories.

GitHub: micrometer-metrics/micrometer

Maven Central: io.micrometer:micrometer-core:1.12.5

5. Massive Voxel Manipulation (World Generation)
   If your science mod involves massive terraforming (like automated quarry machines, nuclear explosions, or generating custom underground research facilities), standard World.setBlockState() calls will cause cascading chunk updates and crash the server.

FastAsyncWorldEdit (FAWE) API: While FAWE is known as a server plugin, it provides a highly optimized API for developers. It directly manipulates the chunk PalettedContainer arrays and lighting engines asynchronously, completely bypassing the standard Minecraft block update loops. You can use their API to instantly generate a 100x100 block structure or compute a massive crater explosion in milliseconds with zero server lag.

GitHub: IntellectualSites/FastAsyncWorldEdit

Maven: com.fastasyncworldedit:FastAsyncWorldEdit-Core:2.9.2
----
1. Embedded Web Servers & Browser Telemetry (Java Maven)
   If you want players to monitor their nuclear reactors, automated factories, or base security from an actual web browser or mobile phone outside of Minecraft:

Javalin: An extremely lightweight, high-performance web framework for Java (built on top of Jetty). It allows you to spin up a REST API and WebSocket server directly inside the Minecraft server with just three lines of code. Players can connect via a local port (e.g., http://localhost:7000) to view a live web UI of their in-game chemical factory.

GitHub: javalin/javalin

Maven Central: io.javalin:javalin:6.1.3

Java-WebSocket: A pure Java, zero-dependency WebSocket server and client library. Ideal for streaming real-time JSON or binary telemetry from in-game machines directly to external dashboards or Discord bots with minimal latency.

GitHub: TooTallNate/Java-WebSocket

Maven Central: org.java-websocket:Java-WebSocket:1.5.6

2. Genetic Algorithms & Evolutionary Biology (Java Maven)
   If your science mod features selective plant breeding, mutated bacterial cultures, or automated optimization algorithms (e.g., evolving a power grid's routing efficiency over generations):

Jenetics: An advanced, highly optimized Genetic Algorithm and Evolutionary Programming library written in Java. It separates chromosome representations, gene mutations, and crossover operators from the evaluation pipeline. You can use it to build intricate biological breeding mechanics where organisms mathematically inherit, mutate, and optimize traits across generations.

GitHub: jenetics/jenetics

Maven Central: io.jenetics:jenetics:8.0.0

3. Constructive Solid Geometry (CSG) & 3D Mesh Slicing (Java Maven)
   If your mod includes custom laser cutters, mining lasers that physically slice geometry, or dynamic fluid volume rendering:

JCSG (Java Constructive Solid Geometry): A pure Java CSG library that performs boolean operations (Union, Difference, Intersection) on 3D polygon meshes. Instead of using predefined block states, you can take an arbitrary 3D model and subtract a sphere or cylinder from it in real-time, generating a clean polygonal mesh of the damaged or modified machinery.

GitHub: miho/JCSG

Maven Central: eu.mihosoft.vrl.jcsg:jcsg:0.5.7

Poly2Tri (Poly2Tri-Java): A fast 2D Constrained Delaunay Triangulation library. Essential if you are converting 2D vector shapes (like dynamic wire routing diagrams, fluid cross-sections, or floor plans) into triangulated polygon vertex buffers for rendering.

GitHub: jdiemke/poly2tri-java

Maven Central: org.poly2tri:poly2tri-core:0.1.2

4. Machine Learning & Predictive Modeling (Java Maven)
   If you want in-game AI terminals that predict power failure times, optimize item sorting based on usage patterns, or classify scanner imagery:

Tribuo: A complete machine learning library developed by Oracle Labs. It offers classification, regression, clustering, and anomaly detection entirely in Java, with strong type safety. You can train lightweight linear models or decision trees on your server to dynamically adjust machine power consumption based on historical player behavior.

GitHub: oracle/tribuo

Maven Central: org.tribuo:tribuo-all:4.3.1

5. Dynamic Runtime Textures & Image Processing (Java Maven)
   For scientific cameras, in-game CRT computer monitors, or procedural oscilloscope displays that must render textures at runtime:

TwelveMonkeys ImageIO: A collection of plugins and extensions for Java's javax.imageio. It dramatically improves format support (including HDR, TIFF, and exotic color profiles) and provides ultra-fast resampling and scaling algorithms that outperform standard AWT graphics pipelines.

GitHub: haraldk/TwelveMonkeys

Maven Central: com.twelvemonkeys.imageio:imageio-core:3.10.1
----
1. Astrophysics & Orbital Mechanics (Java Maven)
   If your mod involves space exploration, satellites, custom solar systems, or calculating accurate planetary orbits and eclipse events:

Orekit: A low-level, industrial-grade space flight dynamics library written entirely in Java. It handles Keplerian and non-Keplerian orbital propagation, celestial frame transformations, ground-station visibility calculations, and atmospheric drag models. It is the exact engine needed if you want in-game satellites that follow real orbital physics.

GitHub: Orekit/orekit

Maven Central: org.orekit:orekit:12.1

Hipparchus: The underlying mathematics library powering Orekit (a fork and modernization of Apache Commons Math). It provides advanced numerical integrators (Runge-Kutta, Dormand-Prince), ODE solvers, and spherical geometry calculations.

GitHub: Hipparchus-Math/hipparchus

Maven Central: org.hipparchus:hipparchus-core:3.1

2. In-Game Radio, Audio Streams & VoIP (Minecraft API & Maven)
   If you are designing walkie-talkies, submarine hydrophones, radiation Geiger counters, or encrypted audio frequencies:

Simple Voice Chat (Plasmo / SVC API): The standard proximity voice mod for modern Minecraft. Its developer API allows you to intercept player audio streams, apply custom digital DSP filters (like low-pass filters for radio crackle or underwater muffled effects), and create custom virtual audio transmitters (broadcast towers, P.A. systems).

GitHub: henkelmax/simple-voice-chat

CurseForge: Simple Voice Chat

Opus-Java: Java bindings for the native libopus audio codec. If you need to compress, encode, and transmit custom audio streams between game clients and custom radio receivers with ultra-low latency and minimal bandwidth usage.

GitHub: discord-jda/opus-java

Maven Central: club.minnced:opus-java:1.1.1

3. In-Game Web Browsers & WebViews (Minecraft API)
   If you want computer terminal blocks to display live web pages, interactive HTML5/CSS control panels, or render live Canvas dashboards directly inside the Minecraft 3D world:

MCEF (Minecraft Chromium Embedded Framework): Embeds a full Chromium browser instance into Minecraft's OpenGL rendering pipeline. It renders dynamic web pages directly onto block faces or GUI screens, supporting JavaScript execution, WebGL, and video playback.

GitHub: CinemaMod/mcef

CurseForge: MCEF

4. Zero-Copy Serialization & Protocols (Java Maven)
   If you need to stream millions of telemetry points (e.g., live radar points or high-frequency power grid updates) without allocating any intermediate objects on the JVM heap:

FlatBuffers (Google): An ultra-efficient cross-platform serialization library. Unlike JSON, Protocol Buffers, or Kryo, FlatBuffers allows you to access serialized data directly from an off-heap ByteBuffer without unpacking or parsing it first. This completely eliminates CPU parsing overhead and garbage collection pauses during network packet processing.

GitHub: google/flatbuffers

Maven Central: com.google.flatbuffers:flatbuffers-java:24.3.25

Cap’n Proto (Capnproto-Java): Another zero-copy RPC and serialization system that treats memory layouts as the wire format, matching or exceeding FlatBuffers' access speeds for massive structured data packets.

GitHub: capnproto/capnproto-java

Maven Central: org.capnproto:runtime:0.1.17

5. Time-Series Metrics & Industrial Historians (Java Maven)
   If your mod includes SCADA control systems, automated factories, or nuclear monitors that need to record and query seconds-by-seconds historical metrics (temperature logs, power consumption curves):

QuestDB (Embedded Java Client): An ultra-fast, SQL-compatible time-series database designed for financial and telemetry data. It processes data using SIMD-accelerated execution pipelines and can ingest millions of metrics per second directly into partitioned, memory-mapped disk files.

GitHub: questdb/questdb

Maven Central: io.questdb:questdb:8.0.2
----
1. Printed Circuit Board (PCB) & Auto-Routing Algorithms (Java Maven)
   If you are designing in-game electronics, programmable logic boards, or automated cable management where wires must find optimal paths without overlapping:

FreeRouting (Core Java Router): The geometric routing core behind modern open-source PCB design tools. It features topological optimization, Dijkstra-based maze search, and spring-relaxation algorithms to auto-route traces across multiple layers while enforcing clearance constraints.

GitHub: freerouting/freerouting

Maven Central: com.github.freerouting:freerouting:2.0.2

AStar-Grid (Hierarchical Pathfinding): For routing cables and fluid pipes across 3D chunk boundaries without scanning every intermediate block, hierarchical pathfinding abstracts chunks into coarse nodes before calculating precise block connections.

GitHub: searchneer/AStar-Pathfinder

2. Geospatial Coordinate Systems & Projections (Java Maven)
   If your mod includes satellite reconnaissance, planetary mapping, real-world terrain generation, or compass triangulation:

Proj4J: A pure Java port of the PROJ.4 cartographic projection library. It converts coordinates between hundreds of geographic coordinate reference systems (WGS84, UTM, Mercator, Lambert Conformal Conic). Perfect for mapping spherical planet coordinates onto flat in-game 2D radar screens or map items.

GitHub: locationtech/proj4j

Maven Central: org.locationtech.proj4j:proj4j:1.3.0

H3-Java (Uber's Discrete Global Grid): A hexagonal spatial indexing system. Instead of square voxel grids (which have diagonal distortion issues), H3 divides spherical surfaces into a hierarchy of hexagons. Ideal for global satellite scanning grids, planetary biome distributions, and heat dispersal modeling.

GitHub: uber/h3-java

Maven Central: com.uber:h3:3.7.2

3. Sandboxed Virtual Machines & Assembly Emulation (Java Maven)
   If you want in-game microcontrollers, programmable robotics, or industrial SCADA units that run compiled bytecode safely without crashing the JVM:

Wasmtime-Java / WasmEdge Java: Run WebAssembly (WASM) modules inside Java. Players can compile their automation scripts from C, Rust, Zig, or Go directly to .wasm files and execute them inside sandboxed, memory-isolated in-game virtual chips with zero host vulnerability.

GitHub: kawamuray/wasmtime-java

Maven Central: io.github.kawamuray.wasmtime:wasmtime-java:0.18.0

RISC-V-Java (RV32I Emulator): A lightweight 32-bit RISC-V integer emulator in pure Java. Allows players to write actual assembly instructions to control industrial machinery, read digital bus registers, and drive display outputs.

GitHub: ksco/riscv-emulator

4. Reactive Event Streams & Signal Processing (Java Maven)
   If your mod manages thousands of interconnected machines, pressure sensors, and alarms that need to react to threshold changes asynchronously without polling loops:

RxJava 3: A library for composing asynchronous and event-based programs using observable sequences. Instead of having 500 machines poll their adjacent pipes every tick, sensors publish data streams (Observable<PressureChange>), and machines subscribe to updates, filter spikes, and throttle calculations automatically using functional operators.

GitHub: ReactiveX/RxJava

Maven Central: io.reactivex.rxjava3:rxjava:3.1.8

Disruptor-Proxy: A zero-allocation reactive wrapper around the LMAX Disruptor ring buffer to process high-throughput sensor telemetry.

5. Persistent Lock-Free Indexing (Off-Heap Search)
   When searching massive inventories, digital storage networks, or spatial coordinate indexes without triggering garbage collection:

LMDBJava: A high-performance Java binding for the Lightning Memory-Mapped Database (LMDB). It provides ultra-fast, B+ tree key-value storage directly in off-heap memory, supporting concurrent read transactions with zero locks and zero heap allocation.

GitHub: lmdbjava/lmdbjava

Maven Central: org.lmdbjava:lmdbjava:0.9.0

RoaringBitmap: A compressed bitmap format that allows you to perform set operations (AND, OR, XOR) on millions of 32-bit/64-bit integer IDs (like chunk coordinates, item metadata hashes, or visited path nodes) in sub-microsecond time.

GitHub: RoaringBitmap/RoaringBitmap

Maven Central: org.roaringbitmap:RoaringBitmap:1.0.5
----
1. Computer Vision & Visual Feature Extraction (Java Maven)If your mod includes automated optical sorters, camera drones, laser scanners, or visual item recognition without relying on external native binaries:BoofCV: An advanced, open-source Computer Vision library written from scratch in pure Java. It includes fast image filtering, edge detection (Canny, Sobel), motion tracking, fiducial marker recognition (QR/AprilTag), and 2D/3D feature matching (SURF, SIFT, ORB). You can use it to build in-game security cameras that track moving entities or automated inspection lines that scan incoming item textures.GitHub: lessthanoptimal/BoofCVMaven Central: org.boofcv:boofcv-all:1.1.42. 3D Convex Hulls & Volumetric Geometry (Java Maven)If your machinery calculates dynamic hitboxes, laser-melted debris bounds, or collision approximations for non-standard rotating shapes:QuickHull3D: A pure Java implementation of the 3D QuickHull algorithm by John Lloyd. It computes the 3D convex hull of an arbitrary set of 3D point vectors in $O(n \log n)$ time. It allows you to dynamically enclose complex multiblock machinery or particle clouds in an optimized bounding polyhedron for raycasts and proximity checks.GitHub: QuickHull3D/quickhull3dMaven Central: com.github.quickhull3d:quickhull3d:1.0.03. High-Dimensional Vector Search & Spatial KNN (Java Maven)When you need to perform nearest-neighbor queries across millions of coordinate vectors, sound sources, or material property profiles:HNSWLib-Java (Hierarchical Navigable Small World): A high-performance Java binding/implementation for approximate nearest neighbor (ANN) search. Standard spatial tree lookups (like Octrees or KD-Trees) degrade when searching across multi-variable continuous spaces (e.g., matching a complex chemical formula against thousands of known compounds); HNSW graphs traverse multi-dimensional data in logarithmic time.GitHub: stepstone-tech/hnswlib-javaMaven Central: com.stepstone.search.hnswlib:hnswlib-core:1.1.04. Deterministic State Machines for Industrial PLCs (Java Maven)If you are modeling realistic industrial automation, assembly lines, or nuclear safety interlocks where state transitions must be strictly validated:Squirrel-Foundation: A lightweight, high-performance State Machine library for Java. It supports nested (hierarchical) states, transition conditions, entry/exit actions, and asynchronous event triggers with minimal memory overhead. Ideal for programming realistic Programmable Logic Controllers (PLCs) where machines transition through states like INITIALIZING -> IDLE -> RUNNING -> FAULT_RECOVERY.GitHub: hekailiang/squirrel-foundationMaven Central: org.squirrelframework:squirrel-foundation:0.3.105. Cellular Automata & Lattice Boltzmann Fluid Dynamics (Java Maven)For calculating 2D/3D aerodynamic airflow, chimney smoke dispersion, or pressurized gas expansion across discrete voxel grids:J-LBM (Java Lattice Boltzmann Model): Lattice Boltzmann methods model fluid and gas flow by tracking particle distributions on a regular lattice rather than solving continuous Navier-Stokes equations. Because the computation maps directly to discrete grid cells (like Minecraft blocks), it allows for real-time wind tunnels, convective heat transfer, and gas diffusion modeling directly on the chunk coordinate grid.GitHub: florian-buechner/J-LBM
----
Here is the next tier of specialized libraries, diving into deep learning execution, graph databases, advanced pathfinding, high-performance compression, and 3D rigid body physics.1. Deep Learning & Neural Networks (Java Maven)If you want to move beyond basic algorithms and actually embed real AI into your mod (e.g., an automated sorting machine that uses an image classification model to categorize blocks, or an NPC that uses a real language model to converse):DJL (Deep Java Library): An open-source library built by Amazon that allows you to run PyTorch, TensorFlow, and ONNX Runtime models natively inside Java without needing to bridge to Python. You can train a neural network externally, export the model, load it directly into your Minecraft mod, and run inference locally on the player's CPU/GPU.  GitHub: deepjavalibrary/djlMaven Central: ai.djl:api:0.30.0 (Plus your engine of choice, e.g., ai.djl.pytorch:pytorch-engine)2. Advanced Pathfinding & Logistics Routing (Java Maven)When A* pathfinding isn't enough because you have automated trains, drones, or logistical trucks moving across a factory spanning thousands of chunks:GraphHopper: A highly optimized, memory-efficient routing engine originally designed to calculate GPS routes across the real-world OpenStreetMap data. By mapping your in-game rails or roads as a GraphHopper network, you can instantly calculate the fastest route between two bases 10,000 blocks apart, taking into account speed limits, one-way pipes, and turn costs.  GitHub: graphhopper/graphhopperMaven Central: com.graphhopper:graphhopper-core:9.13. Graph Databases & Complex Recipe Chains (Java Maven)If you are building an automated crafting system that needs to calculate the absolute most efficient way to craft a complex machine (like an ME Auto-Crafter), standard SQL databases struggle with recursive dependencies.Neo4j Embedded: A native Java graph database. Instead of rows and columns, it stores data as "Nodes" (Items) and "Edges" (Crafting Recipes). You can embed Neo4j directly into the Minecraft server JVM and use its Cypher query language to ask questions like: "Find the cheapest path to craft a Quantum Solar Panel, given the materials currently in my storage network."GitHub: neo4j/neo4jMaven Central: org.neo4j:neo4j:5.23.04. High-Performance Packet Compression (Java Maven)If your mod syncs massive amounts of data—like a live 3D hologram of a nuclear reactor's core, or the entire state of a factory's pipe network—standard Minecraft network packets will choke the connection.Zstd-jni: A Java Native Interface binding for Facebook's Zstandard (Zstd) compression algorithm. Zstd provides compression ratios comparable to Deflate/GZIP but is vastly faster at both compressing and decompressing. By intercepting your custom mod packets and running them through Zstd before sending them to the client, you can reduce network bandwidth by 80% without burning server tick time.GitHub: luben/zstd-jniMaven Central: com.github.luben:zstd-jni:1.5.6-45. 3D Rigid Body Physics & Joints (Java Maven)If you want to simulate realistic physics for specific entities—like a mechanical robotic arm with hinges, a pendulum-based generator, or vehicles with suspension—without overriding the entire Minecraft physics engine (like Valkyrien Skies does):Ode4j: A pure Java port of the Open Dynamics Engine (ODE), a staple in simulation and game development. It provides advanced rigid body dynamics, joint constraints (ball-and-socket, hinge, slider), and friction models. You can run the physics simulation in the background and simply update your Minecraft entity's position and rotation visually to match the ODE math.GitHub: tzaeschko/ode4jMaven Central: org.ode4j:ode4j:0.4.5
----
1. Immediate Mode GUIs & Developer Tools (Java Maven)If you are developing complex custom physics engines, rendering pipelines, or fluid dynamics within your mod, Minecraft's default UI is too slow and rigid for building live debugging tools or data overlays.imgui-java: A highly optimized JNI binding for Dear ImGui, the C++ industry standard for game engine tooling. It allows you to render complex, high-performance debug windows, graph plotters, variable sliders, and memory inspectors directly over your Minecraft screen with practically zero overhead.GitHub: Spair/imgui-javaMaven Central: io.github.spair:imgui-java-binding:1.86.112. Mathematical Optimization & Linear Algebra (Java Maven)If you found EJML or Apache Commons Math too slow for your specific needs, and you need to optimize massive logistical equations (like determining the absolute maximum throughput of a factory with 1,000 interacting machines):ojAlgo: Highly regarded as the fastest pure Java linear algebra library available. It is entirely zero-dependency and specializes in dense matrix mathematics and mathematical programming. It includes built-in solvers for Linear Programming (LP), Quadratic Programming (QP), and Mixed-Integer Programming (MIP), making it the ultimate engine for "factory planner" algorithms.  GitHub: optimatika/ojAlgoMaven Central: org.ojalgo:ojalgo:53.0.03. Expert Systems & Rule Engines (Java Maven)If your science mod involves thousands of complex chemical reactions (e.g., if Temperature > 500K AND Pressure > 2 atm AND Catalyst is Present AND Gas is O2 -> Trigger Combustion), writing these as nested Java if/else statements becomes an unmaintainable nightmare.Drools (KIE): An enterprise-grade Business Rules Management System (BRMS) backed by the Phreak algorithm (an evolution of ReteOO). Instead of hardcoding logic, you define chemical reactions or machine behaviors in declarative .drl text files. You feed the current state of a machine into the Drools engine, and it mathematically evaluates which rules should fire with incredible speed.GitHub: kiegroup/droolsMaven Central: org.drools:drools-engine:8.44.0.Final4. Hash Functions & Memory Indexing (Java Maven)When you are caching chunk data, assigning unique IDs to fluid networks, or validating network packets, using Java's default String.hashCode() is slow and leads to collisions.Zero-Allocation-Hashing (OpenHFT): A library specifically designed for low-latency systems. It provides Java implementations of modern, non-cryptographic hash functions like xxHash, MurmurHash3, and CityHash. Its defining feature is that it can hash arrays, strings, or direct off-heap memory blocks without creating a single temporary object, keeping your JVM garbage collector completely dormant.  GitHub: OpenHFT/Zero-Allocation-HashingMaven Central: net.openhft:zero-allocation-hashing:0.165. Multi-Agent Simulation (Java Maven)If your mod includes nanobots, ant colonies, wandering bacterial cultures, or complex crowd behaviors that need to operate continuously without bogging down the Minecraft server with thousands of standard Entity ticks:MASON (Multi-Agent Simulator of Neighborhoods): A fast, discrete-event multi-agent simulation toolkit. You can use it to simulate the behavior of thousands of autonomous agents acting on a 2D or 3D grid in the background. It completely decouples the simulation logic from the visual rendering, meaning you can calculate the swarm's logic asynchronously and only update the visual particle effects on the Minecraft client.GitHub: eclab/masonMaven Central: cs.gmu.edu:mason:20
----
1. Spectral Analysis & Fast Fourier Transforms (FFT) (Java Maven)
   If your mod includes live audio oscilloscopes, radar frequency analysis, seismic wave tracking, or electromagnetic spectrum analyzers:

JTransforms: The fastest, multithreaded, pure Java Fast Fourier Transform library. It computes Discrete Fourier Transforms (DFT), Discrete Cosine Transforms (DCT), and Discrete Sine Transforms (DST) across 1D, 2D, and 3D data. You can feed in raw time-domain waveforms (e.g., audio streams or seismic vibration data) and convert them into frequency spectrum bins to drive real-time graphical frequency displays on in-game screens.

GitHub: wendykierp/JTransforms

Maven Central: com.github.wendykierp:JTransforms:3.1

2. Constraint Programming & Combinatorial Solvers (Java Maven)
   When you need to validate complex multi-block layouts, assign automated work shifts to NPCs, or solve multi-constraint item distribution problems where simple heuristics fail:

Choco Solver: A leading open-source Java library for Constraint Programming (CP). You declare variables and logical/mathematical constraints (e.g., "Pipe A cannot connect to Tank B if Pressure > 50 AND no two radioactive containers can be placed adjacent to each other"), and the solver uses backtracking and constraint propagation to find all valid configurations or prove no solution exists.

GitHub: chocoteam/choco-solver

Maven Central: org.choco-solver:choco-solver:4.10.14

3. N-Dimensional Tensors & Hardware-Accelerated BLAS (Java Maven)
   If you are running continuous 3D field equations (like magnetic field divergence, temperature diffusion across volumes, or quantum state vectors) that require raw native SIMD/GPU vector acceleration:

ND4J (n-dimensional arrays for Java): Part of the Eclipse Deeplearning4j ecosystem, ND4J brings Python NumPy/SciPy-level tensor computing to Java. It offloads matrix operations, matrix multiplications, and tensor broadcasts directly to native BLAS/LAPACK implementations (leveraging CPU AVX-512 instructions or CUDA GPUs) while maintaining off-heap memory safety.

GitHub: eclipse/deeplearning4j

Maven Central: org.nd4j:nd4j-api:1.0.0-M2.1 (accompanied by org.nd4j:nd4j-native)

4. Sub-Microsecond Inter-Process Communication (IPC) (Java Maven)
   If you run a dedicated physics or fluid simulation engine as a separate OS process (e.g., written in Rust/C++) and need to stream chunk and collision data back and forth to the Minecraft JVM without network stack overhead:

Chronicle-Queue: An ultra-low-latency, zero-allocation IPC mechanism utilizing memory-mapped files. It allows two independent processes (or threads) to read and write sequential binary events with sub-microsecond latency and zero Java garbage collection impact. It handles millions of messages per second and automatically persists the event stream to disk for crash recovery.

GitHub: OpenHFT/Chronicle-Queue

Maven Central: net.openhft:chronicle-queue:5.25ea0

5. Distributed Consensus & Machine Clustering (Java Maven)
   If your mod includes high-availability mainframe computers, server-wide power grid control clusters, or replicated databases that must survive node destruction:

SOFAJRaft: An enterprise-grade, high-performance production implementation of the Raft Consensus Algorithm in Java (using Netty and Disruptor under the hood). You can link multiple in-game computer blocks together into a fault-tolerant Raft cluster; if the leader computer is blown up or de-spawned, the remaining nodes elect a new leader and maintain consistent state without data corruption.

GitHub: sofastack/sofa-jraft

Maven Central: com.alipay.sofa:jraft-core:1.3.14
----
1. Text-Based User Interfaces (TUIs) & Terminal OS (Java Maven)
   If you are building programmable in-game computers (similar to OpenComputers) and want them to run a realistic command-line operating system without manually coding text-wrapping and cursor logic in OpenGL:

Lanterna: A Java library for creating text-based GUIs (like classic DOS or Unix curses). It manages a virtual text grid, handling window overlapping, text styling, and UI components (buttons, text boxes) entirely in memory. You can render Lanterna's virtual TextGraphics buffer directly onto a Minecraft DynamicTexture to instantly create highly complex, interactive computer monitors in the 3D world.

GitHub: mabe02/lanterna

Maven Central: com.googlecode.lanterna:lanterna:3.1.2

2. Quantum Computing Simulation (Java Maven)
   If your science mod progresses into the theoretical realm and you want machines that actually utilize quantum logic (e.g., Quantum Teleporters, Entangled Item Routing, or Qubit-based encryption bypasses):

Strange: A quantum computer simulator written in pure Java. It allows you to create quantum circuits, initialize Qubits, and apply real quantum gates (Pauli-X, Hadamard, CNOT). Instead of faking "quantum mechanics" with random number generators, you can run actual quantum superposition and entanglement algorithms to dictate the behavior of your endgame machinery.

GitHub: redfx-java/strange

Maven Central: org.redfx:strange:0.1.1

3. Low-Level Bytecode Engineering (Java Maven)
   When developing low-level ahead-of-time class linking acceleration patches, resolving ClassLoader deadlocks, or mapping precise bytecode injection points during initialization architectures, high-level wrappers like ByteBuddy or Mixin can sometimes lack the necessary granularity.

ASM: The absolute lowest-level, industry-standard Java bytecode manipulation and analysis framework. It allows you to parse .class files directly, trace dependency graphs across class hierarchies before the JVM loads them, and inject raw opcodes on the fly. It operates extremely close to the metal, making it the premier tool for building custom application loaders, profilers, or highly aggressive optimization patches.

GitHub: asm/asm

Maven Central: org.ow2.asm:asm:9.7

4. Ultra-Low Latency UDP Networking (Java Maven)
   If your mod includes a custom external physics engine or a local server architecture that needs to synchronize massive amounts of voxel/fluid data per tick, standard TCP sockets and Minecraft's network stack will bottleneck.

Aeron: An ultra-low-latency, high-throughput UDP messaging protocol used heavily in high-frequency trading. It bypasses the standard OS network kernel stack, utilizing shared memory and lock-free data structures to stream massive binary payloads between processes or servers with near-zero latency and zero JVM allocations.

GitHub: real-logic/aeron

Maven Central: io.aeron:aeron-all:1.44.1

5. Peer-to-Peer Mesh Networking (Java Maven)
   If you are designing an in-game internet, decentralized faction databases, or wireless data networks where machines must discover and talk to each other across dimensions without a centralized server router:

JGroups: A toolkit for reliable multicast communication. It allows independent nodes (e.g., computer blocks spread across the Minecraft server) to form a peer-to-peer mesh cluster. It automatically handles node discovery, handles network partitions (if a chunk unloads and splits the network), and guarantees message delivery and ordering across the decentralized machine grid.

GitHub: belaban/JGroups

Maven Central: org.jgroups:jgroups:5.3.6.Final
----
1. Hardware-Accelerated GPU Compute (Java Maven)
   If you have a fluid dynamics simulation or thousands of axis-aligned bounding box (AABB) collision checks that are choking the CPU, you can offload the math directly to the graphics card without writing custom GLSL shaders.

TornadoVM: A plugin for the JVM that automatically compiles standard Java code and multi-threaded loops into OpenCL, CUDA, or PTX to run directly on dedicated GPUs or FPGAs. If your science mod calculates massive 3D fluid propagation grids, you can write the logic in standard Java and let TornadoVM execute it on the GPU, achieving up to 50x performance gains over traditional CPU execution.

GitHub: beehive-lab/TornadoVM

Maven Central: uk.ac.manchester.tornado:tornado-api:1.0.6

2. Formal Verification & Digital Logic Solvers (Java Maven)
   Since you have previously worked on digital logic design and processor components (like building 4-bit multiplexers and data buses), you may want to mathematically verify that in-game custom circuitry functions correctly before it executes.

Z3 Prover (Java Bindings): Microsoft’s industry-leading Satisfiability Modulo Theories (SMT) solver. Instead of running a simulation tick-by-tick to see if a redstone or logic circuit works, you can define the circuit's logic gates in Z3. The solver will mathematically prove whether there is any possible input state that could cause a deadlock, short circuit, or incorrect bus switch.

GitHub: Z3Prover/z3

Maven Central: com.microsoft.z3:z3:4.12.2

3. Bioinformatics & Virology (Java Maven)
   If your mod includes genetic engineering, virology, or synthesizing custom organic compounds beyond basic plant breeding:

BioJava: An open-source project dedicated to providing Java tools for processing biological data. It includes parsers for protein structures (PDB), DNA/RNA sequencing manipulation, and sequence alignment algorithms. You can use it to build in-game sequencing machines where players must align actual DNA nucleotides to synthesize custom enzymes or counter-viruses.

GitHub: biojava/biojava

Maven Central: org.biojava:biojava-core:7.1.0

4. Advanced Spatial Indexing (Java Maven)
   When you need to search for entities, machines, or specific blocks inside an arbitrary 3D bounding box (like a radar sweep or an explosive blast radius) and standard Chunk coordinate hashing isn't precise enough:

davidmoten / rtree: An extremely fast, immutable, in-memory 2D and 3D R-Tree implementation. R-Trees group objects by their bounding boxes. When a player fires an in-game radar, the R-Tree allows you to instantly find all machines or entities within that specific geometric radius in logarithmic time, rather than iterating through thousands of block arrays.

GitHub: davidmoten/rtree

Maven Central: com.github.davidmoten:rtree:0.12

5. Extreme-Speed Buffer Compression (Java Maven)
   If Zstd provides too much compression overhead for high-frequency data (like streaming live vertex layouts, custom particle payloads, or massive network syncs every single tick), you need raw speed over compression ratio.

LZ4-Java: JNI bindings for the LZ4 compression algorithm. LZ4 is the fastest compression algorithm available, capable of compressing data at over 500 MB/s and decompressing at multiple GB/s per CPU core. If you are blasting custom engine render data or huge packets between the server and client, LZ4 reduces the payload size without adding any perceptible latency to the tick loop.

GitHub: lz4/lz4-java

Maven Central: org.lz4:lz4-java:1.8.0
----
1. 3D Model Parsing & PBR Material Loading (Java Maven)
   If you are bypassing Minecraft's standard block models to render complex custom machinery, animated robotic arms, or highly detailed vehicles that use Physically Based Rendering (PBR) textures:

JglTF: A library for reading, processing, and accessing glTF 1.0 and 2.0 formats. glTF is the industry standard for transmitting 3D models and scenes. It allows you to load meshes, vertex buffers, skeletal rigs, and PBR material data directly from .gltf or .glb files into your custom OpenGL render pipelines with zero guesswork.

GitHub: javagl/JglTF

Maven Central: de.javagl:jgltf-impl-v2:2.0.3

2. Symbolic Mathematics & Equation Solving (Java Maven)
   If your science mod involves dynamic formulas (e.g., analog RLC circuit transient analysis, custom chemical balancing, or orbital differential equations) where variables are not known at compile time:

Symja (Java Computer Algebra System): A pure Java library for symbolic mathematics, calculus, and equation solving (similar to Mathematica or SymPy). Instead of just calculating 2 + 2 = 4, Symja can symbolically differentiate equations, solve integrals, calculate Taylor series, and simplify complex algebraic expressions on the fly. You can use it to let players input raw mathematical formulas into in-game terminals, which the mod then safely parses and solves algebraically.

GitHub: axkr/symja_android_library (The core library is pure Java)

Maven Central: org.matheclipse:matheclipse-core:3.0.0

3. Off-Heap Memory Pooling & Allocation (Java Maven)
   When you are writing custom rendering pipelines or massive voxel simulations, constantly allocating and garbage collecting byte buffers will destroy your frame rate.

Netty Buffer (PooledByteBufAllocator): While Netty is known as a networking framework, its netty-buffer module can be used completely standalone. It contains a highly optimized Java implementation of the jemalloc memory allocation algorithm. It allows you to create reference-counted, direct (off-heap) memory buffers that are pooled and reused instantly. It is the absolute best way to manage raw binary data, vertex arrays, or compressed chunk payloads without triggering GC pauses.

GitHub: netty/netty

Maven Central: io.netty:netty-buffer:4.1.111.Final

4. Advanced Networking & NIO Frameworks (Java Maven)
   Minecraft's internal networking handles basic packets fine, but if you are building an external client tool, a custom proxy, or transferring gigabytes of terrain/simulation data between decentralized servers independently of the player connection:

Netty Core: The underlying asynchronous event-driven network application framework used by Minecraft itself, but frequently underutilized by modders. Bypassing Minecraft's packet abstraction to write custom Netty ChannelInboundHandler pipelines allows you to create dedicated TCP/UDP sockets for your mod's infrastructure. It is essential if you want your in-game computers to fetch actual internet data or establish encrypted handshake protocols with external APIs.

GitHub: netty/netty

Maven Central: io.netty:netty-all:4.1.111.Final

5. 3D Rigid Body, Soft Body & Cloth Physics (Java / JNI)
   If your mod includes vehicles with actual suspension, robotic ragdolls, or soft materials (like bouncing gelatinous fluids or cloth banners reacting to wind):

LibGDX Bullet Wrapper: A JNI Java wrapper around the industry-standard Bullet Physics Engine (used in GTA IV, Red Dead Redemption, and countless other AAA games). It fully supports 6-Degree-of-Freedom (6DOF) constraint joints, vehicle raycast suspension algorithms, soft-body deformations, and continuous collision detection (CCD) to prevent fast-moving projectiles from clipping through walls.

GitHub: libgdx/libgdx

Maven Central: com.badlogicgames.gdx:gdx-bullet:1.12.1 (requires native libraries from the same group)
----
1. Analog Circuit Simulation (SPICE Engines) & Nodal Analysis (Java Maven)
   While boolean logic gates can be solved with Z3 or LogicNG, simulating raw analog electronics (resistors, capacitors, inductors, diodes, and operational amplifiers) requires solving differential equations using Modified Nodal Analysis (MNA).

CircuitJS / Paul Falstad's Circuit Simulator (Java Source): While famous as a web app, the original engine is written in pure Java. It is an incredibly fast analog circuit simulator that calculates voltage drops, current flow, and capacitor charging states in real-time. If you are building realistic radio transmitters, oscillators, or analog power grids in your mod, you can adapt its core mathematical solver to run natively inside your Minecraft server.

Source: falstad/circuitjs1 (Look into the Java implementation roots or port its core MNA matrix solver).

Alternative: Use EJML (mentioned earlier) to build a custom MNA matrix solver if you want complete control over the physics step.

2. Real-Time Audio DSP & Acoustic Analysis (Java Maven)
   If your mod includes sonar systems, voice-activated locks, acoustic triangulation (finding explosions via sound delay), or real-time pitch detection:

TarsosDSP: An excellent, pure Java library for audio processing. Its primary strength lies in its highly optimized algorithms for Pitch Tracking (YIN, McLeod), Beat Tracking, and Audio Onset Detection. You can intercept incoming audio streams (like proximity voice chat) and use TarsosDSP to instantly determine the exact musical pitch or rhythm someone is speaking/singing with, or apply dynamic VST-style audio effects.

GitHub: JorenSix/TarsosDSP

Maven Central: be.tarsos.dsp:core:2.5

3. Sensor Fusion, Radar & Kalman Filtering (Java Maven)
   If you have in-game entities, drones, or missiles tracking a moving target, standard linear math fails when the target moves erratically or your radar sensors have simulated "noise" and blind spots.

FilterBox / Apache Commons Math (Kalman Filters): A Kalman Filter takes a series of measurements observed over time (containing statistical noise) and produces estimates of unknown variables that tend to be more accurate than those based on a single measurement. If your science mod involves anti-aircraft turrets or guided drones, implementing a Linear or Extended Kalman Filter ensures your turrets can predict exactly where a flying player will be, even if the server drops ticks or your radar sweeps are intermittent.

GitHub (Commons Math): apache/commons-math (See the org.apache.commons.math3.filter package).

4. Advanced Voxel Meshing & Smooth Surface Extraction (Algorithms & Libs)
   Minecraft's standard rendering just draws cubes. If you are generating complex custom fluids, smooth planetary atmospheres, or destructible terrain that deforms naturally rather than in blocks:

Marching Cubes & Dual Contouring (Custom Implementations): While there isn't one definitive Maven library, understanding the algorithms is vital. To convert a 3D grid of scalar values (like a gas density field) into a smooth, renderable OpenGL mesh, you need Marching Cubes or Dual Contouring. By evaluating the density of your gases at the corners of each voxel, you can generate a dynamic, non-blocky triangle mesh. For Minecraft modding, you typically implement these algorithms on top of java.nio.FloatBuffer or Fastutil collections and pass the resulting vertices directly to Flywheel or the Tesselator.

5. Extreme Memory Optimization & Primitive Collections (Java Maven)
   When dealing with massive scientific simulations, standard Java boxing (Integer, Double) creates massive memory overhead. While Fastutil is great, some systems demand even lower latency and open-addressing hash maps.

High Performance Primitive Collections (HPPC): Created by Carrotsearch, HPPC takes a slightly different approach than Fastutil. It focuses entirely on memory layout optimization via Open Addressing with Linear Probing (meaning no linked-list node allocations whatsoever during hash collisions). If you are tracking the integer IDs of 100,000 gas particles or custom energy nodes per tick, HPPC hash maps guarantee that all data stays perfectly contiguous in the CPU L1/L2 cache, drastically reducing cache misses and server lag.

GitHub: carrotsearch/hppc

Maven Central: com.carrotsearch:hppc:0.9.1
----
1. Discrete Event Simulation (DES) (Java Maven)
   If your mod involves massive logistical systems (e.g., millions of items moving through pipes, or heat transferring across thousands of blocks), simulating this tick-by-tick (Continuous Simulation) will eventually kill the server. The solution is Discrete Event Simulation.

Desmo-J: A comprehensive framework for Discrete Event Simulation in Java. Instead of updating every pipe every tick, you schedule events in the future. (e.g., "Item entered Pipe A; schedule 'Item exits Pipe Z' for exactly 40 ticks from now"). The simulation engine sleeps until that specific time arrives, completely bypassing the heavy CPU load of simulating the travel time. This is how you build factory mods that scale infinitely.

GitHub: desmoj/desmoj

Maven Central: de.uni-hamburg.informatik.wsv:desmoj:2.5.1e

2. Advanced Optics, Refraction & Raytracing (Java Math)
   If your mod includes laser relays, prisms, fiber optics, or dynamic mirrors where you need to calculate the exact path of a beam of light as it bounces or bends through different materials:

JOptics (or Custom Vector Math via JOML): While dedicated physics engines exist for rigid bodies, optics are typically solved mathematically. By combining JOML (mentioned earlier for matrices/vectors) with Snell's Law, you can calculate the exact refraction angle of a laser beam passing from air (Index of Refraction 1.0) into a custom glass block (IoR 1.5). You cast a ray, find the intersection normal on the block's hit-box, apply the refraction matrix, and cast a new ray from the exit point.

3. Network Protocol Parsing & Packet Sniffing (Java Maven)
   If your in-game computers need to interface with real-world networks, or if you are building an in-game hacker terminal that intercepts actual data packets:

Pcap4J: A Java wrapper for libpcap/WinPcap. It allows you to capture, dissect, and forge actual network packets from the host operating system. While dangerous to use lightly, it allows you to build in-game servers that can literally ping real-world IP addresses, intercept HTTP requests, and analyze TCP handshakes directly from a Minecraft terminal.

GitHub: kaitoy/pcap4j

Maven Central: org.pcap4j:pcap4j-core:1.8.2

4. Cryptographic Hash Trees & Blockchain Ledgers (Java Maven)
   If your mod features a decentralized in-game economy, un-forgeable documents, or a secure faction claim system that prevents cheating via server data modification:

Merkle Tree Implementations: A Merkle Tree (Hash Tree) is a cryptographic data structure where every leaf node is labeled with the cryptographic hash of a data block. You can use standard hashing libraries (like Bouncy Castle or Google Guava's Hashing class) to build a Merkle Tree. This allows you to create an in-game ledger or "Blockchain" for your mod's economy. Players can mathematically verify that a digital currency or contract hasn't been tampered with, even by a server administrator modifying the NBT files.

5. Bytecode Obfuscation & Security (Java Maven)
   If you have spent thousands of hours writing custom algorithms for your mod's physics and you need to protect your intellectual property, or if you want to implement aggressive anti-cheat mechanics within your client-side jar:

ProGuard / Allatori: While Minecraft modding is heavily open-source, these are the industry standards for Java code shrinking, optimization, and obfuscation. They rename classes, fields, and methods using short, meaningless names, making reverse engineering significantly harder. They also perform deep bytecode-level optimizations that can actually speed up execution in complex physics loops.

GitHub (ProGuard): Guardsquare/proguard

Maven Central: com.guardsquare:proguard-base:7.4.2
----
1. Minecraft Modding APIs & In-Game Frameworks
   Ponder 3D Visual Tutorial API (Create Framework)
   Instead of forcing players to read walls of text or static wikis for complex multiblocks and chemical plants, Create’s Ponder API (available as a standalone library in modern versions) lets you program animated, 3D interactive tutorials directly inside the game world.

What it does: Allows you to script 3D instructional scenes with camera controls, fading blocks, text callouts, laser pointers, and live block animations inside an isolated rendering buffer.

GitHub: Creators-of-Create/Create (Check the Ponder module / standalone Ponder libraries like PonderJS or Create: Ponder API)

CurseForge: Create

EMI / JEI Recipe & Machine Integration API
For any technical or science mod, exposing your custom machine recipes, centrifuge outputs, and chemical formulas to the player's recipe viewer is mandatory.

EMI (Extensible Multipurpose Inventory): The modern, high-performance recipe viewer for Fabric and NeoForge/Forge. Its developer API makes it straightforward to define custom recipe categories, dynamic fluid inputs/outputs, interactive workstation tabs, and drag-and-drop auto-crafting ghosts.

GitHub: emilyploszaj/emi

CurseForge: EMI

CC: Tweaked (ComputerCraft Peripheral API)
If your science mod adds complex machines (nuclear reactors, gas storage tanks, laser drills), allowing players to connect in-game programmable Lua computers directly to them adds massive replayability.

What it does: By implementing IPeripheral on your Block Entity, you expose custom methods (e.g., reactor.getCoreTemperature(), tank.getPressure(), laser.setFrequency(432)) that players can call from in-game Lua terminal scripts.

GitHub: cc-tweaked/CC-Tweaked

CurseForge: CC: Tweaked

Cardinal Components API (CCA - Fabric) / Capabilities (Forge/NeoForge)
When your science mod needs to attach custom metadata—like player radiation exposure, a chunk's tectonic stability, or an item's electrical charge—without subclassing vanilla classes:

Cardinal Components API (Fabric): A modular data attachment framework that allows you to attach custom data components to Entities, ItemStacks, Block Entities, Worlds, and Chunks with automated NBT synchronization across client and server.

GitHub: Ladysnake/Cardinal-Components-API

CurseForge: Cardinal Components

Curios API (Forge/NeoForge) & Trinkets (Fabric)
For wearable science equipment such as Hazmat suits, night-vision HUD goggles, oxygen tanks, or portable battery backpacks:

What it does: Provides a unified accessory and modular equipment slot system so your mod doesn't have to overwrite vanilla armor slots. It includes built-in client rendering hooks to draw 3D equipment on the player model.

GitHub (Curios): TheIllusiveC4/Curios

CurseForge: Curios API

2. Java Maven Libraries (Low-Level Architecture)
   Apache Arrow (Java Columnar In-Memory Vector Engine)
   When your machines or external monitoring tools handle high-frequency time-series data (e.g., recording 100 sensors tracking pressure, temperature, voltage, and gas PPM every single tick):

What it does: Apache Arrow provides a zero-overhead, off-heap columnar memory format. Instead of storing data row-by-row as Java objects (which causes cache misses and high memory usage), Arrow stores vectors contiguously in memory. This enables SIMD vectorization and seamless zero-copy data transfer to external data science tools (Python, Rust, C++).

GitHub: apache/arrow

Maven Central: org.apache.arrow:arrow-vector:16.1.0

Primitive Collections: RoaringBitmap & Fastutil LongSets for Spatial Chunk Lookups
When computing radiation spread, magnetic fields, or pollution drift across a server, tracking loaded chunk coordinates in a standard hash map creates massive memory footprints.

BitSet / Roaring64NavigableMap: Storing 3D chunk coordinates (x, y, z) packed into a single 64-bit long inside a Roaring Bitmap lets you perform intersection, union, and difference operations across millions of coordinates in nanoseconds.

Maven Central: org.roaringbitmap:RoaringBitmap:1.0.5

JSerialComm (Hardware / Serial Port Interface)
For extreme realism or physical hobbyist setups where you want in-game scientific terminals to communicate with physical microcontrollers (Arduino / Raspberry Pi / ESP32) on the player's desk:

What it does: A lightweight, pure Java/JNI library for reading and writing to physical serial (COM) ports. You can build an in-game machine that lights up a real-world physical LED or reads data from a physical hardware potentiometer connected via USB.

GitHub: Fazecast/jSerialComm

Maven Central: com.fazecast:jSerialComm:2.10.4
----
1. Minecraft Modding APIs & Core MechanicsFabric Transfer API / NeoForge Capabilities (Logistics)If your science mod involves complex pipe networks routing items, energy, or fluids, you cannot simply use Inventory or IItemHandler blindly.What it does: The Fabric Transfer API introduces the concept of Transactions. When a pipe wants to pull a fluid from Tank A, send it through Pipe B, and insert it into Machine C, it opens a transaction. If Machine C is full, the API automatically rolls back the entire transaction instantly. This prevents the classic modding bug where fluids "disappear" or duplicate inside pipe networks during server lag.Documentation: Fabric Wiki - Transfer APIPehkui API (Entity & Hitbox Scaling)If your science mod features quantum shrink rays, gigantism serums, or dynamic robotic machinery that can change its physical size:What it does: Pehkui allows you to dynamically scale the visual size, reach distance, movement speed, and physical hitboxes of any entity in real-time. Instead of trying to mathematically rewrite vanilla Minecraft's bounding box logic, you just call Pehkui's API to shrink a player or an entity to 10% of their normal size.  CurseForge: PehkuiGitHub: Virtuoel/PehkuiPolymorph API (Recipe Collision Resolution)A massive problem in science modpacks is recipe collision (e.g., Mod A and Mod B both turn Copper Dust into a Copper Ingot, but players need Mod B's specific ingot for a specialized recipe).What it does: Polymorph provides an API and a UI framework that detects when multiple output recipes share the exact same inputs. It automatically injects a selection button above crafting grids, furnaces, and custom machinery, allowing the player to manually choose which mod's output they want to synthesize.CurseForge: PolymorphGitHub: TheIllusiveC4/Polymorph2. Advanced Java Maven LibrariesEsper (Complex Event Processing - CEP)When your industrial machinery becomes incredibly complex and you need to monitor telemetry patterns over time, standard if/else checks fail.What it does: Esper is a Complex Event Processing (CEP) engine for Java. It allows you to write SQL-like queries against live event streams rather than static databases. You can feed your machine's telemetry into Esper and write a rule like: "If the Reactor Temperature increases by 15% within a sliding 10-second window AND cooling water flow drops below 50mb/t, trigger an emergency SCADA shutdown." It handles the complex timing logic natively.  GitHub: espertechinc/esperMaven Central: com.espertech:esper:7.1.0Javet (Embedded V8 & Node.js Engine)While KubeJS/Rhino and LuaJ are great, they run older JavaScript standards or entirely different syntaxes. If you want in-game programmable computers to run modern, blazing-fast ECMAScript 6 (ES6) or even full Node.js scripts:What it does: Javet embeds Google's V8 Engine directly into Java. It allows players to write modern JavaScript (with Promises, async/await, and arrow functions) inside in-game terminals. Because it runs on V8, it executes at near-native speeds, allowing players to write incredibly complex automation scripts for their factories without lagging the Java server thread.  GitHub: caoccao/JavetMaven Central: com.caoccao.javet:javet:3.1.2V-HACD (Volumetric Hierarchical Approximate Convex Decomposition)If you previously looked at QuickHull3D or LibGDX Bullet physics and realized your machines are concave (e.g., a hollow centrifuge bowl) and standard physics hitboxes act like solid blocks:What it does: V-HACD algorithms take a complex, hollow, or concave 3D mesh (like a custom glTF vehicle or machine) and automatically decompose it into a cluster of smaller convex hulls. This allows realistic physics engines to accurately calculate collisions inside the hollow parts of your model (like items falling perfectly into a hopper model) without destroying CPU performance.GitHub (Java Ports): Often bundled with LibGDX (gdx-bullet) or JMonkeyEngine native physics wrappers.
----
1. Advanced Rendering & Voxel Physics (Minecraft API / Java)
   Sodium / Iris Developer APIs (Custom Render Pipelines)
   If your science mod requires rendering volumetric gas clouds, dynamic laser beams, or custom post-processing shaders, you must integrate with the rendering mods players already use.

What it does: By hooking into the Sodium/Iris rendering pipelines, you can inject custom vertex formats and fragment shaders. Instead of relying on standard Minecraft rendering, you can utilize Iris's GBuffers to render true glowing materials, emissive particle effects, or refraction shaders for your custom fluids while ensuring compatibility with major shader packs.

GitHub (Iris): IrisShaders/Iris

Joml-Ray (Hardware-Accelerated Voxel Raytracing)
Since you've worked with wgpu and custom 3D engines, you might want to perform raytracing for line-of-sight checks (e.g., radar, lasers, radiation) rather than standard AABB intersection.

What it does: An extension for JOML (Java OpenGL Math Library) specifically designed for high-performance ray-AABB and ray-voxel intersection math. It provides ultra-fast algorithms for traversing grid-based voxels (Minecraft chunks) to determine exactly which blocks a laser or radiation beam penetrates before stopping.

GitHub: JOML-CI/joml-ray

Maven: org.joml:joml-ray:1.0.1

2. JVM Introspection & Memory Engineering (Java Maven)
   JOL (Java Object Layout)
   When you are designing massive logistical arrays, chunk-loaded data grids, or custom memory allocators for fluid cells, you need to know exactly how much RAM your objects consume down to the byte.

What it does: JOL analyzes the JVM's actual memory layout. It will tell you precisely how much padding, object header overhead, and reference size your custom BlockEntity or GasParticle class is using. This is crucial for optimizing data structures in a Minecraft mod where millions of objects exist simultaneously.

GitHub: openjdk/jol

Maven Central: org.openjdk.jol:jol-core:0.17

LMAX Collections (Primitive Lock-Free Data Structures)
If Fastutil or HPPC aren't specialized enough for multi-threaded, lock-free performance in your background simulation tick.

What it does: A specialized offshoot of the LMAX Disruptor philosophy, providing collections designed strictly for concurrent, lock-free access. Useful if you have multiple background threads calculating fluid dynamics and writing to a shared chunk data grid simultaneously.

GitHub: real-logic/agrona (Often bundled within the Agrona toolset).

3. In-Game Code Versioning & Repositories (Java Maven)
   JGit (Embedded Git Integration)
   If your mod allows players to write Lua, JavaScript, or custom assembly code for in-game computers, they will quickly want to save, share, and version control their scripts.

What it does: A pure Java implementation of the Git version control system. You can embed JGit directly into your Minecraft mod. When a player writes a script on an in-game terminal, they can literally run git commit and git push to save their in-game code to a real-world GitHub repository, or clone existing scripts from other players directly onto their in-game hard drive.

GitHub: eclipse-jgit/jgit

Maven Central: org.eclipse.jgit:org.eclipse.jgit:6.9.0.202403050737-r

4. Advanced Audio Spatialization (Java Maven)
   OpenAL Soft (via LWJGL 3)
   Minecraft uses OpenAL for 3D positional audio, but it is often severely underutilized by modders who just play simple mono sound events.

What it does: By tapping directly into the LWJGL 3 bindings for OpenAL Soft (which is already bundled in modern Minecraft), you can access advanced DSP effects. You can apply real-time HRTF (Head-Related Transfer Functions) for true 3D binaural audio, apply low-pass filters when a machine is behind a wall, or dynamically adjust pitch and reverb based on the size of the room the player is standing in (using your flood-fill algorithms).

GitHub: LWJGL/lwjgl3 (See the org.lwjgl.openal package).

5. High-Frequency State Synchronization (Minecraft API)
   PacketTweaker / Packet Events (Advanced Protocol Manipulation)
   If your science mod needs to fake block updates to the client (e.g., rendering a massive multiblock structure that doesn't actually exist on the server to save TPS, or applying client-side prediction to fast-moving robotic arms):

What it does: Allows you to intercept, modify, or cancel Minecraft protocol packets before they are serialized by Netty. You can use it to inject custom chunk data, spoof entity positions for smooth client-side interpolation, or compress massive NBT sync packets seamlessly.

GitHub: retrooper/packetevents
----
1. Distributed Computing & Actor Models (Java Maven)If your mod involves massive swarms of entities (like a Tyranid invasion or nanobot clouds), or if you want to spread the load of a factory simulation across multiple physical CPU cores safely:Akka (or Apache Pekko): The industry standard for the Actor Model in Java. Instead of dealing with raw threads and synchronized locks (which cause deadlocks), you create "Actors". Every machine, drone, or pipe in your mod could be an Actor. They communicate by passing immutable messages to each other asynchronously. It completely eliminates race conditions and allows you to distribute processing across 16+ CPU cores seamlessly.GitHub: apache/pekko (Pekko is the open-source fork of Akka)Maven Central: org.apache.pekko:pekko-actor_3:1.0.22. Advanced Reflection & Memory Introspection (Java Maven)When ByteBuddy or Mixin aren't enough, and you need to bypass Java's module system (Project Jigsaw) to read private fields from Minecraft's core engine, or you need to instantiate objects without calling their constructors (useful for deserializing complex NBT graphs):Objenesis: A library designed for one specific task: creating objects without calling their constructors. If you have a massive custom machine network and want to load it from disk without triggering all the heavy initialization logic in the constructors, Objenesis bypasses the standard new keyword entirely.GitHub: easymock/objenesisMaven Central: org.objenesis:objenesis:3.3Burningwave Core: An advanced reflection and classpath scanning framework. It can bypass Java 9+ module restrictions to access Unsafe and read/write private fields at runtime with zero warnings, allowing for deep, aggressive manipulation of the JVM state.GitHub: burningwave/core3. Abstract Syntax Tree (AST) Manipulation (Java Maven)If you are building an in-game compiler (e.g., converting a player's text file into executable Java bytecode) or if you want to write an annotation processor that generates boilerplate code for your custom Minecraft Blocks during compilation:JavaParser: A library that parses Java source code into an Abstract Syntax Tree (AST). You can use it to analyze code, find specific methods, or dynamically generate new Java classes programmatically before compiling them with the javax.tools.JavaCompiler API.GitHub: javaparser/javaparserMaven Central: com.github.javaparser:javaparser-core:3.25.94. Ultra-Fast String Searching & Tokenization (Java Maven)If your mod includes in-game search engines (like an ME Terminal searching through 50,000 items), regex or String.contains() will stutter the client.Aho-Corasick Algorithm (Various Implementations): A string searching algorithm that locates elements of a finite set of strings within an input text simultaneously. It builds a finite state machine (a trie) from the dictionary. If a player types "reactor" into a search bar, this algorithm can scan a list of 100,000 item names in microseconds, operating in $O(n + m + z)$ time.GitHub (Hankcs Implementation): hankcs/AhoCorasickDoubleArrayTrie5. Bytecode Analysis & Call Graphing (Java Maven)If you are trying to reverse-engineer obfuscated Minecraft code, track exactly which methods call which other methods, or build a tool that visualizes the execution flow of a complex machine:SootUp (formerly Soot): A framework for analyzing and transforming Java and Android applications. It can ingest .class files or jars, convert them into an intermediate representation (Jimple), and perform incredibly complex data-flow analysis, call-graph construction, and pointer analysis. It is the heaviest, most powerful static analysis tool available for the JVM.GitHub: soot-oss/SootUpMaven Central: org.soot-oss:sootup.core:1.2.0
----

Для работы с GLSL-шейдерами, кастомными графическими пайплайнами, постобработкой и шейдерными эффектами (как внутри Minecraft, так и на чистой Java/LWJGL) существует несколько уровней инструментов: от инъекций в движок рендеринга до компиляторов и математических библиотек внутри самого GLSL.

1. Minecraft-специфичные библиотеки и Шейдерные API
   Iris API / Oculus API (Интеграция с Deferred Pipelines)
   Если вы пишете кастомные визуальные эффекты (свечение, искажения, кастомные небесные тела, лазеры) и не хотите, чтобы они ломали рендер при установленных шейдерпаках:

Что делает: Предоставляет API для объявления кастомных проходов рендеринга (Render Passes), биндинга собственных текстурных буферов (GBuffers) и передачи динамических uniform-переменных в шейдеры.

GitHub: IrisShaders/Iris

Maven (Fabric): net.coderbot.iris:iris:<version>

Flywheel Shader API (Инстансинг и кастомный вершинный пайплайн)
Что делает: Позволяет писать собственные шейдерные шаблоны (.vert и .frag) для инстансинга. Вы определяете кастомный формат инстанса (InstanceFormat), передаете в буфер матрицы трансформации, цвет, температуру или кастомные данные частиц, а Flywheel транслирует их в оптимизированные атрибуты вершинного шейдера.

GitHub: JozufoZu/Flywheel

Vanilla Core Shaders & RenderTypes (Нативная система Minecraft 1.17+)
Что делает: Начиная с версии 1.17, Minecraft перешел на систему JSON-шейдеров (assets/<modid>/shaders/core/). Вы можете регистрировать свои ShaderInstance, определять кастомные форматы вершин (VertexFormat), передавать uniform-массивы и подменять стандартные шейдеры рендеринга блоков/сущностей без сторонних модов через события RegisterShadersEvent.

2. Java / LWJGL Библиотеки для компиляции и валидации GLSL
   Если вам нужно компилировать, проверять синтаксис или анализировать шейдеры прямо во время работы игры (в рантайме):

LWJGL Shaderc (Runtime GLSL -> SPIR-V Compiler)
Официальные Java-биндинги к библиотеке Shaderc от Google (на базе glslang).

Что делает: Позволяет компилировать исходный код GLSL в байткод SPIR-V прямо из Java-кода в памяти. Выдает подробные логи синтаксических ошибок с номерами строк до передачи шейдера в драйвер OpenGL, что исключает краши JVM из-за кривых шейдеров.

GitHub: google/shaderc

Maven (через LWJGL): org.lwjgl:lwjgl-shaderc:3.3.3

LWJGL SPIRV-Cross (Shader Reflection & Transpilation)
Что делает: Анализирует скомпилированный SPIR-V байткод и выполняет шейдерную рефлексию: автоматически извлекает списки всех uniform, in/out атрибутов, UBO (Uniform Buffer Objects) и их смещения в памяти (offsets) без необходимости вручную парсить исходный код GLSL.

Maven (через LWJGL): org.lwjgl:lwjgl-spvc:3.3.3

3. Встраиваемые GLSL-модули (Математика, Шум и SDF для шейдеров)
   Библиотеки, которые вы подключаете непосредственно внутри ваших файлов .frag и .vert (через директивы #include или склейку строк перед компиляцией):

GLSL-Noise (Stefan Gustavson's Simplex/Perlin Noise)
Стандарт для процедурной генерации в шейдерах (космические туманности, анимация комет, искажение энергии, атмосферный шум).

Что дает: Чистые GLSL-функции для вычисления 2D/3D/4D Classic Perlin Noise, Periodic Noise и высокоскоростного Simplex Noise без использования текстурных сэмплеров (все считается процедурно на GPU).

GitHub: stegu/webgl-noise

Inigo Quilez Distance Functions (SDF для Raymarching)
Если вы делаете лазеры, объемные газы, черные дыры или плавные силовые поля через трассировку лучей (Raymarching) внутри фрагментного шейдера:

Что дает: Готовый набор формул Signed Distance Functions (SDF) для сфер, торов, капсул, цилиндров, а также операторы сглаженного объединения (smin), вычитания и деформации пространства.

Ресурс: iquilezles.org - Distance Functions

GLSL Fast Gaussian Blur & Post-Processing
Что дает: Оптимизированные 9-tap и 13-tap алгоритмы двухпроходного размытия (Gaussian Blur) с аппаратной интерполяцией текстурных координат, алгоритмы тональной компрессии (ACES, Reinhard) и хроматической аберрации.

GitHub: Jam3/glsl-fast-gaussian-blur

4. Архитектурный паттерн: кастомный GLSL Preprocessor
   В OpenGL до версии 4.6 директива #include не поддерживается нативно без расширения GL_ARB_shading_language_include. Чтобы создавать модульные шейдеры, в Java пишут простой препроцессор:

Java
public class ShaderPreprocessor {
public static String processIncludes(String source, Function<String, String> includeResolver) {
StringBuilder result = new StringBuilder();
for (String line : source.split("\\r?\\n")) {
if (line.trim().startsWith("#include") || line.trim().startsWith("#moj_import")) {
String path = line.replaceAll(".*[\"<](.*)[\">].*", "$1");
String includedContent = includeResolver.apply(path);
result.append(processIncludes(includedContent, includeResolver)).append("\n");
} else {
result.append(line).append("\n");
}
}
return result.toString();
}
}
----