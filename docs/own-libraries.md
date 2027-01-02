# CrossWalk's own libraries

Built from public commits of CrossWalk's repositories, by the same workflow and under the same checks as the upstream sources (licence on the allow-list, no Business Source License text in the history or the tree).

| Source | Repository and pinned commit | Published as | Licence |
|---|---|---|---|
| helix-plugin-core | rmansoor/helix-plugin-core, tag v0.4.0, 8303f443 | org.pentaho.helix:helix-plugin-core (and its parent pom) 0.4.0 | Apache-2.0 (LICENSE) |
| vfs-core | rmansoor/vfs, tag v0.1.0, 4a77e3b9 | io.github.rmansoor.vfs:vfs-core (and vfs-parent) 0.1.0 | Apache-2.0 (LICENSE) |
| crosswalk-license-api | this repository, `ours/crosswalk-license-api` | com.crosswalkdata:crosswalk-license-api 0.1.0 | Apache-2.0 (LICENSE) |
| pentaho-platform-helix-10.1 | rmansoor/pentaho-platform, branch helix-10.1, c5c94efd (helix2: 8dc2b6a2) | pentaho:pentaho-platform-api, -core, -repository, -extensions, helix-security-web 10.1.0.0-helix3 (helix2 stays published) | the licence files of the pinned commit, checked by the workflow |

The first two are published at the version their release tag carries, which is a release version that can be uploaded once. The platform modules take a fixed release version because the upstream api is already published under the same coordinates at 10.1.0.0-helix1.
