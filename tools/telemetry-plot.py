"""Draws two recordings of one ride above each other, field by field. Called by: node tools/telemetry.mjs plot before after scenario bike
   Needs matplotlib. Blue is before, orange is after, everywhere."""
import json, sys
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt

job = json.load(open(sys.argv[1])); fields = job['fields']; ink, dim, colours = '#262626', '#707070', ['#257de0', '#f47230']
plt.rcParams.update({'font.size': 9, 'axes.edgecolor': '#c8c8c8', 'text.color': ink, 'axes.labelcolor': dim, 'xtick.color': dim, 'ytick.color': dim})
fig, axes = plt.subplots(len(fields), 1, figsize=(10, 1.5 * len(fields) + 1), sharex=True, squeeze=False)
for ax, (field, unit) in zip(axes[:, 0], fields):
    for k, ride in enumerate(job['two']):
        at, n = ride['names'].index(field), len(ride['names'])
        ax.plot([(i + 1) / 120 for i in range(ride['rows'])], ride['data'][at::n], color=colours[k], linewidth=1.8 if k == 0 else 1.1, label=ride['name'])
    ax.set_title(f'{field} [{unit}]' if unit else field, loc='left', fontsize=9, color=ink); ax.grid(axis='y', color='#ececec', linewidth=.8); ax.set_axisbelow(True)
    for side in ('top', 'right', 'left'): ax.spines[side].set_visible(False)
axes[-1, 0].set_xlabel('seconds'); fig.suptitle(job['title'], x=.01, ha='left', fontsize=12)
fig.legend(*axes[0, 0].get_legend_handles_labels(), loc='upper right', ncol=2, frameon=False); fig.tight_layout(rect=(0, 0, 1, .98)); fig.savefig(job['out'], dpi=120)
