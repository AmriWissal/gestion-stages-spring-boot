(() => {
  if (typeof window.Chart !== 'function') return;
  const palette = ['#0c786e','#25456a','#d99632','#b95360','#7370ac','#319ab2'];
  document.querySelectorAll('.stats .repartition').forEach(panel => {
    const rows = [...panel.querySelectorAll('.valeur')];
    const values = rows.map(row => Number(row.dataset.nombre));
    if (!values.some(n => n > 0)) return;
    const labels = rows.map(row => row.querySelector('dt').textContent);
    const donut = panel.dataset.type === 'statut';
    const colors = rows.map((row,i) => {
      const color = donut ? palette[i % palette.length] :
        panel.dataset.type === 'entreprise' ? palette[0] : palette[1];
      row.style.setProperty('--pastille',color);
      return color;
    });
    const area = panel.querySelector('.trace');
    if (!donut) area.style.height = Math.max(220, rows.length * 39 + 42) + 'px';
    area.hidden = false;
    try {
      const options = {
        responsive:true, maintainAspectRatio:false, animation:false,
        plugins:{legend:{display:false},tooltip:{callbacks:{
          title:items => items.length ? labels[items[0].dataIndex] : '',
          label:item => 'Stages · ' + values[item.dataIndex]
        }}}
      };
      if (donut) options.cutout = '66%';
      else {
        options.indexAxis = 'y';
        options.scales = {
          x:{beginAtZero:true,ticks:{precision:0},grid:{color:'#edf2f5'}},
          y:{grid:{display:false},ticks:{autoSkip:false,callback:i => {
            const label = labels[i] || '';
            return label.length > 18 ? label.slice(0,17) + '…' : label;
          }}}
        };
      }
      new window.Chart(area.querySelector('canvas'), {
        type:donut ? 'doughnut' : 'bar',
        data:{labels,datasets:[{label:'Stages',data:values,backgroundColor:colors,
          borderRadius:5,borderWidth:donut ? 3 : 0,maxBarThickness:22}]},options
      });
      if (!donut) panel.querySelector('details').open = false;
    } catch (error) {
      area.hidden = true;
      console.warn('Graphique indisponible',error);
    }
  });
})();
