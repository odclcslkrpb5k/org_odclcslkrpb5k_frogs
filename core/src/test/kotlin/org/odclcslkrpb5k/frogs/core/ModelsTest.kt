package org.odclcslkrpb5k.frogs.core

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ModelsTest :
    StringSpec({
        "every frog is a whole model, the same on both sides, small enough to draw two at once" {
            for (k in FrogKind.entries) for (p in Pose.entries) {
                val m = FrogModel.of(k, p)
                check(m.size in LEAST_CUBES..MOST_CUBES) { "$k $p: ${m.size} cubes" }
                val shape = m.map { Triple(it.x + 0f, it.y, it.z) }.toSet()
                m.map { Triple(-it.x + 0f, it.y, it.z) }.toSet() shouldBe shape
            }
        }

        "a frog's eyes are on top at the front, its belly underneath, and kinds are marked differently" {
            val m = FrogModel.of(FrogKind.TREE, Pose.SIT)
            val eyes = m.filter { it.color == 'W' || it.color == 'E' }
            check(eyes.isNotEmpty() && eyes.all { it.y > 0f && it.z > 0f }) {
                "eyes not up at the front"
            }
            check(m.any { it.color == 'E' }) { "no pupils" }
            check(m.filter { it.color == 'Q' }.all { it.y < 0f }) { "belly not underneath" }
            val marks =
                FrogKind.entries.map { k -> FrogModel.of(k, Pose.SIT).count { it.color == 'f' } }
            marks.toSet().size shouldBe FrogKind.entries.size
        }

        "a leaping frog stretches out longer than a sitting one; a tucked one is the shortest" {
            val sit = Voxels.length(FrogModel.of(FrogKind.TREE, Pose.SIT))
            val leap = Voxels.length(FrogModel.of(FrogKind.TREE, Pose.LEAP))
            val tuck = Voxels.length(FrogModel.of(FrogKind.TREE, Pose.TUCK))
            check(leap > sit && sit >= tuck) { "leap $leap, sit $sit, tuck $tuck" }
        }

        "bugs are models whose wings beat" {
            for (k in BugKind.entries) {
                check(BugModels.of(k, 0) != BugModels.of(k, 2)) { "$k's wings do not move" }
                check(BugModels.of(k, 0).size in 4..BUG_CUBES) {
                    "$k: ${BugModels.of(k, 0).size} cubes"
                }
            }
        }

        "a backflip turns a frog's nose up and over; a spin turns it about; turns keep its shape" {
            val nose = listOf(Voxel(0f, 0f, 10f, 'F'))
            val up = Voxels.place(nose, View(flip = (Math.PI / 2).toFloat())).single()
            check(up.y > 9f) { "a quarter flip did not lift the nose: $up" }
            val about = Voxels.place(nose, View(yaw = Math.PI.toFloat())).single()
            check(about.near > 9f) { "half a spin did not turn the nose to the camera: $about" }
            // A turn moves cubes but keeps their distances (a frog does not stretch as it flips).
            val tail = Voxel(0f, 3f, -4f, 'F')
            for (view in
                listOf(
                    View(flip = 1.1f),
                    View(roll = 0.7f),
                    View(flip = 0.4f, roll = 1.3f, yaw = 2f),
                )) {
                val (a, b) = Voxels.place(nose + tail, view)
                val d =
                    (a.x - b.x) * (a.x - b.x) +
                        (a.y - b.y) * (a.y - b.y) +
                        (a.near - b.near) * (a.near - b.near)
                check(kotlin.math.abs(d - 9f - 196f) < 0.01f) { "$view stretched it: $d" }
            }
        }
    })

private const val LEAST_CUBES = 300
private const val MOST_CUBES = 4000
private const val BUG_CUBES = 120
